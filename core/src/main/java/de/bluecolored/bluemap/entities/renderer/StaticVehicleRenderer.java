/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.renderer;

import com.flowpowered.math.vector.Vector3d;
import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.RenderSettings;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.map.hires.entity.special.SpecialEntityRenderUtil;
import de.bluecolored.bluemap.core.map.hires.entity.special.StaticItemRenderer;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.entitystate.Part;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Element;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;
import de.bluecolored.bluemap.entities.entity.StaticVehicle;

import java.util.ArrayList;
import java.util.Map;

/** Static renderer for persisted boat, minecart and end-crystal state. */
public class StaticVehicleRenderer extends CustomResourceModelRenderer {
    private final StaticItemRenderer itemRenderer;
    private final TextureGallery textureGallery;

    public StaticVehicleRenderer(ResourcePack resourcePack, TextureGallery textureGallery,
                                 RenderSettings renderSettings) {
        super(resourcePack, textureGallery, renderSettings);
        this.itemRenderer = new StaticItemRenderer(resourcePack, textureGallery, renderSettings);
        this.textureGallery = textureGallery;
    }

    @Override
    public void render(Entity entity, BlockNeighborhood block, Part part, TileModelView tileModel) {
        if (!(entity instanceof StaticVehicle vehicle)) return;
        String id = entity.getId().getValue();
        if (id.equals("end_crystal")) renderCrystal(entity, vehicle, block, tileModel);
        else if (id.contains("minecart")) renderMinecart(entity, block, tileModel);
        else renderBoat(entity, vehicle, block, tileModel);
        if (part.isTransformed()) tileModel.transform(part.getTransformMatrix());
    }

    private void renderMinecart(Entity entity, BlockNeighborhood block, TileModelView model) {
        Model minecart = model("entity/generated/vehicles/minecart");
        super.render(entity, block, minecart, TintColorProvider.NO_TINT, model);

        Key payload = switch (entity.getId().getValue()) {
            case "tnt_minecart" -> Key.minecraft("tnt");
            case "chest_minecart" -> Key.minecraft("chest");
            case "hopper_minecart" -> Key.minecraft("hopper");
            case "furnace_minecart" -> Key.minecraft("furnace");
            case "spawner_minecart" -> Key.minecraft("spawner");
            case "command_block_minecart" -> Key.minecraft("command_block");
            default -> null;
        };
        if (payload == null) return;
        int start = model.getTileModel().size();
        if (itemRenderer.render(entity, block, new ItemStackData(payload), "fixed", model.initialize())) {
            model.initialize(start).translate(-0.5f, -0.5f, -0.5f)
                    .scale(0.75f, 0.75f, 0.75f).translate(0f, 0.72f, 0f);
        }
    }

    private void renderBoat(Entity entity, StaticVehicle vehicle, BlockNeighborhood block, TileModelView model) {
        String id = entity.getId().getValue();
        boolean chest = id.equals("chest_boat") || id.contains("chest_boat") || id.contains("chest_raft");
        String wood = boatWood(id, vehicle.variantName());
        Model boat = model("entity/generated/vehicles/" + (chest ? "chest_boat/" : "boat/") + wood);
        if (boat == null && !wood.equals("oak"))
            boat = model("entity/generated/vehicles/" + (chest ? "chest_boat/oak" : "boat/oak"));
        super.render(entity, block, boat, TintColorProvider.NO_TINT, model);
    }

    private void renderCrystal(Entity entity, StaticVehicle crystal, BlockNeighborhood block, TileModelView model) {
        Model source = model("entity/generated/vehicles/end_crystal");
        if (source == null) return;
        if (crystal.shouldShowBottom()) renderFiltered(entity, block, source, "base", model, 1f, 0f);
        renderFiltered(entity, block, source, "glass", model, 1.45f, 45f);
        renderFiltered(entity, block, source, "glass", model, 1.05f, -30f);
        renderFiltered(entity, block, source, "cube", model, 0.9f, 20f);
        renderBeam(entity, crystal, block, model);
    }

    private void renderFiltered(Entity entity, BlockNeighborhood block, Model source, String name,
                                TileModelView view, float scale, float yaw) {
        ArrayList<Element> elements = new ArrayList<>();
        for (Element element : source.getElements()) if (name.equals(element.getName())) elements.add(element.copy());
        int start = view.getTileModel().size();
        super.render(entity, block, new Model(source.getTextures(), elements.toArray(Element[]::new)),
                TintColorProvider.NO_TINT, view.initialize());
        view.initialize(start).scale(scale, scale, scale).rotate(yaw, 0f, 1f, 0f);
    }

    private void renderBeam(Entity entity, StaticVehicle crystal, BlockNeighborhood block, TileModelView view) {
        Vector3d target = beamTarget(crystal.getBeamTarget());
        if (target == null || entity.getPos() == null) return;
        Vector3d delta = target.sub(entity.getPos()).add(0.5, 0.5, 0.5);
        double length = delta.length();
        if (length < 0.001 || length > 4096) return;
        Key texture = Key.minecraft("entity/end_crystal/end_crystal_beam");
        if (!textureGallery.contains(texture)) return;
        int material = textureGallery.get(texture);
        int start = view.getTileModel().size();
        TileModelView beam = view.initialize();
        SpecialEntityRenderUtil.addBox(beam, material, -0.045f, 0f, -0.045f,
                0.045f, (float) length, 0.045f, block.getSunLightLevel(), 15);
        double horizontal = Math.hypot(delta.getX(), delta.getZ());
        float pitch = (float) Math.toDegrees(Math.atan2(horizontal, delta.getY()));
        float yaw = (float) Math.toDegrees(Math.atan2(delta.getX(), delta.getZ()));
        view.initialize(start).rotate(pitch, 1f, 0f, 0f).rotate(yaw, 0f, 1f, 0f).translate(0f, 1f, 0f);
    }

    private static Vector3d beamTarget(Object raw) {
        if (!(raw instanceof Map<?, ?> map)) return null;
        Object x = map.containsKey("X") ? map.get("X") : map.get("x");
        Object y = map.containsKey("Y") ? map.get("Y") : map.get("y");
        Object z = map.containsKey("Z") ? map.get("Z") : map.get("z");
        if (x instanceof Number nx && y instanceof Number ny && z instanceof Number nz)
            return new Vector3d(nx.doubleValue(), ny.doubleValue(), nz.doubleValue());
        return null;
    }

    private Model model(String path) {
        return new ResourcePath<Model>(Key.MINECRAFT_NAMESPACE, path).getResource(getModelProvider());
    }

    static String boatWood(String id, String nbtType) {
        if (!nbtType.isBlank()) return normalizeWood(nbtType);
        String result = id.replace("_chest_boat", "").replace("_chest_raft", "")
                .replace("_boat", "").replace("_raft", "");
        return normalizeWood(result);
    }

    private static String normalizeWood(String value) {
        return switch (value) {
            case "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo" -> value;
            default -> "oak";
        };
    }
}
