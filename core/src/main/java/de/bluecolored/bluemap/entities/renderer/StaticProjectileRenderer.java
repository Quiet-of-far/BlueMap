/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.renderer;

import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.RenderMaterial;
import de.bluecolored.bluemap.core.map.hires.RenderSettings;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.map.hires.entity.special.SpecialEntityRenderUtil;
import de.bluecolored.bluemap.core.map.hires.entity.special.StaticItemRenderer;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;
import de.bluecolored.bluemap.entities.entity.DroppedItem;

/** Deterministic static equivalents of the 1.21.1 projectile renderers. */
final class StaticProjectileRenderer {
    private final StaticItemRenderer itemRenderer;
    private final TextureGallery textures;
    private final CustomResourceModelRenderer modelRenderer;

    StaticProjectileRenderer(ResourcePack resourcePack, TextureGallery textures, RenderSettings settings) {
        this.itemRenderer = new StaticItemRenderer(resourcePack, textures, settings);
        this.textures = textures;
        this.modelRenderer = new CustomResourceModelRenderer(resourcePack, textures, settings);
    }

    void render(Entity entity, DroppedItem data, BlockNeighborhood block, TileModelView target) {
        String id = entity.getId().getValue();
        switch (id) {
            case "arrow", "spectral_arrow" -> renderArrow(entity, id, block, target);
            case "trident" -> renderTrident(entity, block, target);
            case "dragon_fireball" -> renderSprite(entity, Key.minecraft("entity/enderdragon/dragon_fireball"), 1f, block, target);
            case "wind_charge", "breeze_wind_charge" -> renderWindCharge(entity, block, target);
            case "llama_spit" -> renderSprite(entity, Key.minecraft("entity/llama/spit"), 0.5f, block, target);
            case "shulker_bullet" -> renderSprite(entity, Key.minecraft("entity/shulker/spark"), 0.5f, block, target);
            case "wither_skull" -> renderSprite(entity, Key.minecraft("entity/wither/wither_invulnerable"), 0.65f, block, target);
            default -> renderThrownItem(entity, data, block, target);
        }
    }

    private void renderWindCharge(Entity entity, BlockNeighborhood block, TileModelView target) {
        Model model = new ResourcePath<Model>(Key.MINECRAFT_NAMESPACE,
                "entity/generated/projectiles/wind_charge").getResource(modelRenderer.getModelProvider());
        if (model == null) return;
        modelRenderer.render(entity, block, model, CustomResourceModelRenderer.TintColorProvider.NO_TINT,
                RenderMaterial.NO_CULL | RenderMaterial.TRANSLUCENT | RenderMaterial.FULLBRIGHT,
                target.initialize());
    }

    private void renderArrow(Entity entity, String id, BlockNeighborhood block, TileModelView target) {
        Key texture = Key.minecraft("entity/projectiles/" + (id.equals("spectral_arrow") ? "spectral_arrow" : "arrow"));
        if (!textures.contains(texture)) return;
        int material = RenderMaterial.pack(textures.get(texture), RenderMaterial.NO_CULL);
        int start = target.getTileModel().size();
        SpecialEntityRenderUtil.addDoubleSidedQuad(target.initialize(), material,
                -0.45f, -0.45f, 0.45f, 0.45f, 0f,
                block.getSunLightLevel(), block.getBlockLightLevel());
        int cross = target.getTileModel().size();
        SpecialEntityRenderUtil.addDoubleSidedQuad(target.initialize(), material,
                -0.45f, -0.45f, 0.45f, 0.45f, 0f,
                block.getSunLightLevel(), block.getBlockLightLevel());
        target.initialize(cross).rotate(90f, 0f, 1f, 0f);
        orientPitch(entity, target.initialize(start));
    }

    private void renderTrident(Entity entity, BlockNeighborhood block, TileModelView target) {
        int start = target.getTileModel().size();
        if (!itemRenderer.render(entity, block, new ItemStackData(Key.minecraft("trident")), "fixed", target.initialize())) return;
        target.initialize(start).translate(-0.5f, -0.5f, -0.5f)
                .scale(0.8f, 0.8f, 0.8f);
        orientPitch(entity, target.initialize(start));
    }

    private void renderThrownItem(Entity entity, DroppedItem data, BlockNeighborhood block, TileModelView target) {
        ItemStackData stack = data.stack();
        if (stack == null) stack = defaultItem(entity.getId().getValue());
        if (stack == null) return;
        int start = target.getTileModel().size();
        if (!itemRenderer.render(entity, block, stack, "ground", target.initialize())) return;
        target.initialize(start).translate(-0.5f, -0.5f, -0.5f).scale(0.65f, 0.65f, 0.65f);
        orientPitch(entity, target.initialize(start));
    }

    private void renderSprite(Entity entity, Key texture, float scale,
                              BlockNeighborhood block, TileModelView target) {
        if (!textures.contains(texture)) return;
        int flags = RenderMaterial.NO_CULL | RenderMaterial.TRANSLUCENT | RenderMaterial.FULLBRIGHT;
        int material = RenderMaterial.pack(textures.get(texture), flags);
        int start = target.getTileModel().size();
        SpecialEntityRenderUtil.addDoubleSidedQuad(target.initialize(), material,
                -0.5f, -0.5f, 0.5f, 0.5f, 0f, block.getSunLightLevel(), 15);
        target.initialize(start).scale(scale, scale, scale);
        orientPitch(entity, target.initialize(start));
    }

    private static void orientPitch(Entity entity, TileModelView target) {
        if (entity.getRotation() != null)
            target.rotate(-entity.getRotation().getY(), 1f, 0f, 0f);
    }

    private static ItemStackData defaultItem(String id) {
        String item = switch (id) {
            case "snowball", "egg", "ender_pearl", "eye_of_ender", "experience_bottle" -> id;
            case "fireball", "small_fireball" -> "fire_charge";
            case "firework_rocket" -> "firework_rocket";
            case "potion" -> "splash_potion";
            default -> null;
        };
        return item == null ? null : new ItemStackData(Key.minecraft(item));
    }
}
