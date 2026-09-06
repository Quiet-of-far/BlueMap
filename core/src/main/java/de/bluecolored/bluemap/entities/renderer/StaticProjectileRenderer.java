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
public final class StaticProjectileRenderer {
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
        addArrow(target, textures.get(texture), block.getSunLightLevel(), block.getBlockLightLevel(),
                entity.getRotation().getX(), entity.getRotation().getY());
    }

    /** ArrowRenderer (1.21.1), shake=0. Six source quads, atlas 32x32. */
    public static void addArrow(TileModelView target, int material, int sky, int light, float yaw, float pitch) {
        int start = target.getTileModel().size();
        quad(target, material, sky, light, new float[]{-7,-2,-2, -7,-2,2, -7,2,2, -7,2,-2},
                new float[]{0,.15625f, .15625f,.15625f, .15625f,.3125f, 0,.3125f});
        quad(target, material, sky, light, new float[]{-7,2,-2, -7,2,2, -7,-2,2, -7,-2,-2},
                new float[]{0,.15625f, .15625f,.15625f, .15625f,.3125f, 0,.3125f});
        for (int i = 1; i <= 4; i++) {
            int first = target.getTileModel().size();
            quad(target, material, sky, light, new float[]{-8,-2,0, 8,-2,0, 8,2,0, -8,2,0},
                    new float[]{0,0, .5f,0, .5f,.15625f, 0,.15625f});
            target.initialize(first).rotate(i * 90f, 1, 0, 0);
        }
        target.initialize(start).translate(-4,0,0).scale(.05625f,.05625f,.05625f)
                .rotate(45,1,0,0).rotate(pitch,0,0,1).rotate(yaw - 90,0,1,0);
    }

    private static void quad(TileModelView target, int material, int sky, int light, float[] p, float[] uv) {
        int first = target.initialize().add(2);
        var tile = target.getTileModel();
        int[][] triangles = {{0,1,2}, {0,2,3}};
        for (int i = 0; i < 2; i++) {
            int a = triangles[i][0], b = triangles[i][1], c = triangles[i][2];
            int face = first + i;
            tile.setPositions(face, p[3*a],p[3*a+1],p[3*a+2], p[3*b],p[3*b+1],p[3*b+2], p[3*c],p[3*c+1],p[3*c+2]);
            tile.setUvs(face,uv[2*a],uv[2*a+1],uv[2*b],uv[2*b+1],uv[2*c],uv[2*c+1]);
            tile.setMaterialIndex(face,material).setSunlight(face,sky).setBlocklight(face,light)
                    .setColor(face,1,1,1).setAOs(face,1,1,1);
        }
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
