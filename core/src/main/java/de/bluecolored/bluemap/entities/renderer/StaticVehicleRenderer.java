/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package de.bluecolored.bluemap.entities.renderer;

import com.flowpowered.math.vector.Vector3d;
import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.RenderSettings;
import de.bluecolored.bluemap.core.map.hires.RenderMaterial;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.map.hires.block.BlockStateModelRenderer;
import de.bluecolored.bluemap.core.map.hires.entity.special.SpecialEntityRenderUtil;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.entitystate.Part;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Element;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.BlockState;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.entities.entity.StaticVehicle;

import java.util.ArrayList;
import java.util.Map;
import java.util.function.Predicate;
import de.bluecolored.bluemap.core.util.math.Color;

/** Static renderer for persisted boat, minecart and end-crystal state. */
public class StaticVehicleRenderer extends CustomResourceModelRenderer {
    private final TextureGallery textureGallery;
    private final BlockStateModelRenderer blockRenderer;

    public StaticVehicleRenderer(ResourcePack resourcePack, TextureGallery textureGallery,
                                 RenderSettings renderSettings) {
        super(resourcePack, textureGallery, renderSettings);
        this.textureGallery = textureGallery;
        this.blockRenderer = new BlockStateModelRenderer(resourcePack, textureGallery, renderSettings);
    }

    @Override
    public void render(Entity entity, BlockNeighborhood block, Part part, TileModelView tileModel) {
        if (!(entity instanceof StaticVehicle vehicle)) return;
        String id = entity.getId().getValue();
        if (id.equals("end_crystal")) renderCrystal(entity, vehicle, block, tileModel);
        else if (id.contains("minecart")) renderMinecart(entity, vehicle, block, tileModel);
        else renderBoat(entity, vehicle, block, tileModel);
        if (part.isTransformed()) tileModel.transform(part.getTransformMatrix());
    }

    private void renderMinecart(Entity entity, StaticVehicle vehicle, BlockNeighborhood block, TileModelView model) {
        Model minecart = model("entity/generated/vehicles/minecart");
        super.render(entity, block, minecart, TintColorProvider.NO_TINT, model);

        BlockState payload = vehicle.resolvedDisplayState();
        if (payload == null) payload = defaultPayload(entity.getId().getValue(), vehicle);
        if (payload == null) return;
        int start = model.getTileModel().size();
        boolean oldCulling = block.isModelFaceCullingEnabled();
        block.setModelFaceCullingEnabled(false);
        block.setIndependentModelLighting(block.getSunLightLevel(), block.getBlockLightLevel());
        try {
            blockRenderer.render(block, payload, model.initialize(), new Color());
        } finally {
            block.clearIndependentModelLighting();
            block.setModelFaceCullingEnabled(oldCulling);
        }
        model.initialize(start)
                .translate(-0.5f, -0.5f, -0.5f)
                .rotate(90f, 0f, 1f, 0f)
                .scale(0.75f, 0.75f, 0.75f)
                .translate(0f, 0.375f + vehicle.resolvedDisplayOffset() / 16f, 0f);
    }

    private void renderBoat(Entity entity, StaticVehicle vehicle, BlockNeighborhood block, TileModelView model) {
        String id = entity.getId().getValue();
        boolean chest = id.equals("chest_boat") || id.contains("chest_boat") || id.contains("chest_raft");
        String wood = boatWood(id, vehicle.variantName());
        Model boat = model("entity/generated/vehicles/" + (chest ? "chest_boat/" : "boat/") + wood);
        if (boat == null && !wood.equals("oak"))
            boat = model("entity/generated/vehicles/" + (chest ? "chest_boat/oak" : "boat/oak"));
        super.render(entity, block, filter(boat, element -> !"water_patch".equals(element.getName())),
                TintColorProvider.NO_TINT, RenderMaterial.NO_CULL, model);
    }

    private void renderCrystal(Entity entity, StaticVehicle crystal, BlockNeighborhood block, TileModelView model) {
        Model source = model("entity/generated/vehicles/end_crystal");
        if (source == null) return;
        if (crystal.shouldShowBottom())
            renderCrystalPart(entity, block, source, "base", model, 0);
        renderCrystalPart(entity, block, source, "glass", model, 1);
        renderCrystalPart(entity, block, source, "glass", model, 2);
        renderCrystalPart(entity, block, source, "cube", model, 3);
        renderBeam(entity, crystal, block, model);
    }

    private void renderCrystalPart(Entity entity, BlockNeighborhood block, Model source, String name,
                                   TileModelView view, int stage) {
        ArrayList<Element> elements = new ArrayList<>();
        for (Element element : source.getElements()) if (name.equals(element.getName())) elements.add(element.copy());
        int start = view.getTileModel().size();
        super.render(entity, block, new Model(source.getTextures(), elements.toArray(Element[]::new)),
                TintColorProvider.NO_TINT, RenderMaterial.NO_CULL | RenderMaterial.FULLBRIGHT, view.initialize());

        // EndCrystalRenderer at deterministic time zero. PoseStack appends
        // transforms; TileModelView transforms vertices immediately, so walk
        // the nested stack from the innermost operation back to the outermost.
        TileModelView rendered = view.initialize(start);
        for (int layer = stage; layer > 0; layer--) {
            rendered.rotate(60f, 1f, 0f, 1f);
            if (layer > 1) rendered.scale(0.875f, 0.875f, 0.875f);
        }
        if (stage > 0) rendered.translate(0f, 0.95f, 0f); // 1.5 + getY(0) / 2
        rendered.translate(0f, -0.5f, 0f).scale(2f, 2f, 2f);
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

    private static Model filter(Model source, Predicate<Element> keep) {
        if (source == null || source.getElements() == null) return source;
        ArrayList<Element> elements = new ArrayList<>();
        for (Element element : source.getElements()) if (element != null && keep.test(element)) elements.add(element.copy());
        return new Model(source.getTextures(), elements.toArray(Element[]::new));
    }

    private static BlockState defaultPayload(String id, StaticVehicle vehicle) {
        return switch (id) {
            case "tnt_minecart" -> new BlockState(Key.minecraft("tnt"));
            case "chest_minecart" -> new BlockState(Key.minecraft("chest"), Map.of("facing", "north", "type", "single", "waterlogged", "false"));
            case "hopper_minecart" -> new BlockState(Key.minecraft("hopper"), Map.of("enabled", "true", "facing", "down"));
            case "furnace_minecart" -> new BlockState(Key.minecraft("furnace"), Map.of(
                    "facing", furnaceFacing(vehicle), "lit", Boolean.toString(vehicle.hasFuel())));
            case "spawner_minecart" -> new BlockState(Key.minecraft("spawner"));
            case "command_block_minecart" -> new BlockState(Key.minecraft("command_block"), Map.of("conditional", "false", "facing", "north"));
            default -> null;
        };
    }

    static String furnaceFacing(StaticVehicle vehicle) {
        double x = vehicle.getPushX(), z = vehicle.getPushZ();
        if (Math.abs(x) > Math.abs(z)) return x >= 0 ? "east" : "west";
        if (Math.abs(z) > 1.0e-6) return z >= 0 ? "south" : "north";
        return "north";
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
