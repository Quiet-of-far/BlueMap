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
package de.bluecolored.bluemap.core.map.hires.entity.special;

import com.google.gson.JsonObject;
import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.RenderSettings;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.map.hires.entity.ResourceModelRenderer;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.Texture;
import de.bluecolored.bluemap.core.util.math.Color;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;

import java.util.Map;

/** Static equivalents of Minecraft's block-entity-without-level item renderers. */
final class SpecialItemRenderer {
    private static final Map<String, Integer> DYE_COLORS = Map.ofEntries(
            Map.entry("white",0xF9FFFE), Map.entry("orange",0xF9801D), Map.entry("magenta",0xC74EBD),
            Map.entry("light_blue",0x3AB3DA), Map.entry("yellow",0xFED83D), Map.entry("lime",0x80C71F),
            Map.entry("pink",0xF38BAA), Map.entry("gray",0x474F52), Map.entry("light_gray",0x9D9D97),
            Map.entry("cyan",0x169C9C), Map.entry("purple",0x8932B8), Map.entry("blue",0x3C44AA),
            Map.entry("brown",0x835432), Map.entry("green",0x5E7C16), Map.entry("red",0xB02E26),
            Map.entry("black",0x1D1D21));

    private final ResourcePack resourcePack;
    private final TextureGallery textureGallery;
    private final ResourceModelRenderer modelRenderer;
    private final PlayerSkinResolver skinResolver;

    SpecialItemRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings renderSettings) {
        this.resourcePack = resourcePack;
        this.textureGallery = textureGallery;
        this.modelRenderer = new ResourceModelRenderer(resourcePack, textureGallery, renderSettings);
        this.skinResolver = new PlayerSkinResolver(textureGallery);
    }

    boolean render(Entity entity, BlockNeighborhood block, ItemStackData item,
                   ItemModelResolver.ResolvedModel resolved, TileModelView target) {
        JsonObject special = resolved.special();
        String type = shortName(string(special, "type", ""));
        ResourcePath<Model> modelPath = modelPath(type, item, special);
        Model model = modelPath == null ? null : resourcePack.getModels().get(modelPath);
        if (model != null && model.getElements() != null) {
            int tint = dyeColor(type, item, special);
            int skin = "player_head".equals(type) ? skinResolver.material(component(item, "minecraft:profile")) : -1;
            modelRenderer.render(entity, block, model,
                    (index, color) -> setColor(color, tint),
                    texture -> skin >= 0 && isPlayerTexture(texture) ? skin : -1,
                    target);
            return target.getSize() > 0;
        }

        // Some vanilla special renderers have no JSON geometry (notably shield
        // and hand-held trident). Keep them visible using the base model's
        // particle material instead of silently producing zero geometry.
        Model base = resourcePack.getModels().get(resolved.path());
        ResourcePath<Texture> particle = particle(base);
        int material = textureGallery.get(particle);
        SpecialEntityRenderUtil.addBox(target, material, .125f,.125f,.4375f,.875f,.875f,.5625f,
                block.getSunLightLevel(), block.getBlockLightLevel());
        return true;
    }

    private static ResourcePath<Model> modelPath(String type, ItemStackData item, JsonObject special) {
        String id = item.getId().getValue();
        return switch (type) {
            case "player_head" -> path("entity/player_head");
            case "head" -> path("entity/" + headName(id));
            case "banner" -> path("entity/banner");
            case "shulker_box" -> path("entity/dyed_shulker_box");
            case "bed" -> path("entity/bed/" + shortName(string(special, "texture", colorPrefix(id))) + "_head");
            case "chest" -> path("entity/chest/normal");
            case "conduit" -> path("entity/conduit");
            case "decorated_pot" -> path("entity/decorated_pot");
            default -> null;
        };
    }

    private static String headName(String id) {
        return switch (id) {
            case "skeleton_skull", "wither_skeleton_skull", "zombie_head", "creeper_head", "dragon_head", "piglin_head" -> id;
            default -> "player_head";
        };
    }

    private static int dyeColor(String type, ItemStackData item, JsonObject special) {
        if ("banner".equals(type)) return DYE_COLORS.getOrDefault(string(special, "color", colorPrefix(item.getId().getValue())), 0xffffff);
        if ("shulker_box".equals(type)) return DYE_COLORS.getOrDefault(colorPrefix(item.getId().getValue()), 0xffffff);
        return 0xffffff;
    }

    private static String colorPrefix(String id) {
        for (String color : DYE_COLORS.keySet()) if (id.startsWith(color + "_")) return color;
        return "white";
    }

    private static Object component(ItemStackData item, String key) {
        Object value = item.getComponents().get(key);
        return value != null ? value : item.getComponents().get(key.substring("minecraft:".length()));
    }

    private static ResourcePath<Texture> particle(Model model) {
        if (model == null || model.getTextures().get("particle") == null) return ResourcePack.MISSING_TEXTURE;
        return model.getTextures().get("particle").getTexturePath(model.getTextures()::get);
    }

    private static boolean isPlayerTexture(ResourcePath<Texture> texture) {
        return texture != null && texture.getValue().startsWith("entity/player/");
    }

    private static void setColor(Color color, int rgb) {
        color.set((rgb >> 16 & 0xff) / 255f, (rgb >> 8 & 0xff) / 255f, (rgb & 0xff) / 255f, 1f, true);
    }

    private static ResourcePath<Model> path(String value) { return new ResourcePath<>("minecraft", value); }
    private static String string(JsonObject object, String key, String fallback) {
        return object != null && object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsString() : fallback;
    }
    private static String shortName(String value) {
        int colon = value.indexOf(':'); return colon < 0 ? value : value.substring(colon + 1);
    }
}
