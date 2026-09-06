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
import de.bluecolored.bluemap.core.map.hires.RenderSettings;
import de.bluecolored.bluemap.core.map.hires.RenderMaterial;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.entitystate.Part;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Element;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.TextureVariable;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.Texture;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.entities.entity.VanillaMob;
import de.bluecolored.bluemap.entities.entity.ArmorStand;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.awt.image.BufferedImage;
import java.util.concurrent.ConcurrentHashMap;

/** Data-driven renderer for persistent static states of generated vanilla mobs. */
public class VanillaMobRenderer extends CustomResourceModelRenderer {
    private static final String[] DYES = {
            "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
    };
    private static final int[] DYE_RGB = {
            0xf9fffe, 0xf9801d, 0xc74ebd, 0x3ab3da, 0xfed83d, 0x80c71f, 0xf38baa, 0x474f52,
            0x9d9d97, 0x169c9c, 0x8932b8, 0x3c44aa, 0x835432, 0x5e7c16, 0xb02e26, 0x1d1d21
    };
    private final Map<Integer, Key> wolfCollars = new ConcurrentHashMap<>();
    private final VanillaEntityRenderRecipe recipe;

    public VanillaMobRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings renderSettings) {
        super(resourcePack, textureGallery, renderSettings);
        this.recipe = VanillaEntityRenderRecipe.forVersion(resourcePack.getMinecraftVersionId());
    }

    @Override
    public void render(Entity entity, BlockNeighborhood block, Part part, TileModelView tileModel) {
        if (!(entity instanceof VanillaMob mob)) return;
        int entityStart = tileModel.getTileModel().size();
        String id = entity.getId().getValue();
        Model model = new ResourcePath<Model>(Key.MINECRAFT_NAMESPACE, "entity/generated/" + id)
                .getResource(getModelProvider());
        if (model == null) {
            super.render(entity, block, model, TintColorProvider.NO_TINT, tileModel);
            return;
        }

        model = filterParts(model, element -> visiblePart(id, mob, element));
        Key baseTexture = selectTexture(id, mob);
        if (baseTexture != null) model = bindTexture(model, baseTexture);
        super.render(entity, block, model, TintColorProvider.NO_TINT, RenderMaterial.NO_CULL, tileModel);

        // Persisted overlay states. Optional missing resources are skipped by
        // the common renderer instead of producing the missing-texture pattern.
        if (id.equals("creeper") && mob.isPoweredState()) renderOverlay(entity, block, model,
                Key.minecraft("entity/creeper/creeper_armor"), tileModel);
        if (id.equals("strider") && mob.hasSaddle()) renderOverlay(entity, block, model,
                Key.minecraft("entity/strider/strider_saddle"), tileModel);
        if (id.equals("wolf") && mob.isTamed()) {
            Key collar = wolfCollar(mob.getCollarColor());
            if (collar != null) renderOverlay(entity, block, model, collar, tileModel);
        }
        if (id.equals("spider") || id.equals("cave_spider"))
            renderOverlay(entity, block, model, Key.minecraft("entity/spider_eyes"), tileModel);
        if (id.equals("enderman"))
            renderOverlay(entity, block, model, Key.minecraft("entity/enderman/enderman_eyes"), tileModel);
        if (id.equals("phantom"))
            renderOverlay(entity, block, model, Key.minecraft("entity/phantom_eyes"), tileModel);
        if (id.equals("warden")) {
            renderOverlay(entity, block, model, Key.minecraft("entity/warden/warden_bioluminescent_layer"), tileModel);
            renderLayer(entity, block, "warden_pulsating_spots",
                    Key.minecraft("entity/warden/warden_pulsating_spots_1"), tileModel);
            renderLayer(entity, block, "warden_pulsating_spots",
                    Key.minecraft("entity/warden/warden_pulsating_spots_2"), tileModel);
            renderOverlay(entity, block, model, Key.minecraft("entity/warden/warden_heart"), tileModel);
        }
        if (id.equals("slime"))
            renderLayer(entity, block, "slime_outer", Key.minecraft("entity/slime/slime"), tileModel);
        if (id.equals("breeze")) {
            renderLayer(entity, block, "breeze_wind", Key.minecraft("entity/breeze/breeze_wind"), tileModel);
            Model unfiltered = new ResourcePath<Model>(Key.MINECRAFT_NAMESPACE, "entity/generated/breeze")
                    .getResource(getModelProvider());
            renderOverlay(entity, block, filterParts(unfiltered, e -> "eyes".equals(e.getName())),
                    Key.minecraft("entity/breeze/breeze_eyes"), tileModel);
        }
        if (id.equals("wither") && mob.isWitherPowered())
            renderLayer(entity, block, "wither_armor", Key.minecraft("entity/wither/wither_armor"), tileModel);
        if (id.equals("stray"))
            renderLayer(entity, block, "stray_clothing", Key.minecraft("entity/skeleton/stray_overlay"), tileModel);
        if (id.equals("bogged"))
            renderLayer(entity, block, "bogged_clothing", Key.minecraft("entity/skeleton/bogged_overlay"), tileModel);
        if (id.equals("drowned"))
            renderLayer(entity, block, "drowned_clothing", Key.minecraft("entity/zombie/drowned_outer_layer"), tileModel);

        float scale = recipe.scale(id, mob);
        tileModel.initialize(entityStart);
        if (scale != 1f) tileModel.scale(scale, scale, scale);
        if (part.isTransformed()) tileModel.transform(part.getTransformMatrix());
    }

    private void renderOverlay(Entity entity, BlockNeighborhood block, Model geometry, Key texture,
                               TileModelView tileModel) {
        if (getTextureGallery().contains(texture)) {
            super.render(entity, block, bindTexture(geometry, texture), TintColorProvider.NO_TINT,
                    RenderMaterial.NO_CULL | RenderMaterial.ADDITIVE | RenderMaterial.FULLBRIGHT |
                            RenderMaterial.NO_DEPTH_WRITE, tileModel);
        }
    }

    private void renderLayer(Entity entity, BlockNeighborhood block, String layer, Key texture,
                             TileModelView tileModel) {
        if (!getTextureGallery().contains(texture)) return;
        Model geometry = new ResourcePath<Model>(Key.MINECRAFT_NAMESPACE, "entity/generated/layers/" + layer)
                .getResource(getModelProvider());
        if (geometry != null) {
            int start = tileModel.getTileModel().size();
            int flags = RenderMaterial.NO_CULL;
            if (layer.contains("outer") || layer.contains("wind"))
                flags |= RenderMaterial.TRANSLUCENT | RenderMaterial.NO_DEPTH_WRITE;
            if (layer.contains("spots"))
                flags |= RenderMaterial.ADDITIVE | RenderMaterial.FULLBRIGHT | RenderMaterial.NO_DEPTH_WRITE;
            if (layer.equals("wither_armor")) flags |= RenderMaterial.ADDITIVE;
            super.render(entity, block, bindTexture(geometry, texture), TintColorProvider.NO_TINT, flags, tileModel);
            if (layer.equals("wither_armor"))
                for (int i = start; i < tileModel.getTileModel().size(); i++)
                    tileModel.getTileModel().setColor(i, .5f, .5f, .5f);
        }
    }

    private Key wolfCollar(int color) {
        int index = color >= 0 && color < DYE_RGB.length ? color : 14;
        Key cached = wolfCollars.get(index);
        if (cached != null) return cached;
        Key sourceKey = Key.minecraft("entity/wolf/wolf_collar");
        Texture source = getTextureGallery().getTexture(sourceKey);
        if (source == null) return null;
        try {
            BufferedImage input = source.getTextureImage();
            BufferedImage output = new BufferedImage(input.getWidth(), input.getHeight(), BufferedImage.TYPE_INT_ARGB);
            int dye = DYE_RGB[index];
            int dr = dye >> 16 & 0xff, dg = dye >> 8 & 0xff, db = dye & 0xff;
            for (int y = 0; y < input.getHeight(); y++) for (int x = 0; x < input.getWidth(); x++) {
                int pixel = input.getRGB(x, y);
                int a = pixel >>> 24;
                int r = (pixel >> 16 & 0xff) * dr / 255;
                int g = (pixel >> 8 & 0xff) * dg / 255;
                int b = (pixel & 0xff) * db / 255;
                output.setRGB(x, y, a << 24 | r << 16 | g << 8 | b);
            }
            Key created = de.bluecolored.bluemap.core.map.hires.entity.special.SpecialEntityRenderUtil
                    .registerTextureKey(getTextureGallery(), "wolf-collar", output);
            wolfCollars.putIfAbsent(index, created);
            return created;
        } catch (java.io.IOException ignored) {
            return null;
        }
    }

    private Key selectTexture(String id, VanillaMob mob) {
        List<Key> candidates = switch (id) {
            case "parrot" -> List.of(Key.minecraft("entity/parrot/parrot_" + parrotVariant(mob)));
            case "rabbit" -> List.of(Key.minecraft("entity/rabbit/" + rabbitVariant(mob)));
            case "mooshroom" -> List.of(Key.minecraft("entity/cow/" +
                    ("brown".equals(mob.variantName()) ? "brown" : "red") + "_mooshroom"));
            case "panda" -> List.of(Key.minecraft("entity/panda/" + pandaVariant(mob)));
            case "shulker" -> mob.getColor() >= 0 && mob.getColor() < DYES.length
                    ? List.of(Key.minecraft("entity/shulker/shulker_" + DYES[mob.getColor()]),
                              Key.minecraft("entity/shulker/shulker"))
                    : List.of(Key.minecraft("entity/shulker/shulker"));
            case "strider" -> List.of(Key.minecraft("entity/strider/" +
                    ("cold".equals(mob.variantName()) ? "strider_cold" : "strider")),
                    Key.minecraft("entity/strider/strider"));
            case "wither" -> mob.usesWitherInvulnerableTexture()
                    ? List.of(Key.minecraft("entity/wither/wither_invulnerable"),
                              Key.minecraft("entity/wither/wither"))
                    : List.of(Key.minecraft("entity/wither/wither"));
            case "wolf" -> wolfTextures(mob);
            default -> List.of();
        };
        for (Key candidate : candidates) if (getTextureGallery().contains(candidate)) return candidate;
        return null; // retain the generated model's version-appropriate default binding
    }

    private List<Key> wolfTextures(VanillaMob mob) {
        String variant = mob.variantName();
        if (variant.isEmpty()) variant = "wolf";
        else if (!variant.startsWith("wolf_")) variant = "wolf_" + variant;
        String suffix = mob.isAngryState() ? "_angry" : mob.isTamed() ? "_tame" : "";
        ArrayList<Key> keys = new ArrayList<>();
        keys.add(Key.minecraft("entity/wolf/" + variant + suffix));
        keys.add(Key.minecraft("entity/wolf/wolf" + suffix));
        keys.add(Key.minecraft("entity/wolf/wolf"));
        return keys;
    }

    private static String parrotVariant(VanillaMob mob) {
        int value = mob.getLegacyVariant() instanceof Number n ? n.intValue() : 0;
        return switch (value) {
            case 1 -> "blue"; case 2 -> "green"; case 3 -> "yellow_blue"; case 4 -> "grey";
            default -> "red_blue";
        };
    }

    private static String rabbitVariant(VanillaMob mob) {
        return switch (mob.getRabbitType()) {
            case 1 -> "white"; case 2 -> "black"; case 3 -> "white_splotched";
            case 4 -> "gold"; case 5 -> "salt"; case 99 -> "caerbannog"; default -> "brown";
        };
    }

    private static String pandaVariant(VanillaMob mob) {
        String gene = mob.getMainGene() == null ? "normal" : mob.getMainGene().toString().toLowerCase();
        if ((gene.equals("brown") || gene.equals("weak"))
                && (mob.getHiddenGene() == null || !gene.equals(mob.getHiddenGene().toString().toLowerCase()))) {
            gene = "normal";
        }
        return switch (gene) {
            case "aggressive", "brown", "lazy", "playful", "weak", "worried" -> gene + "_panda";
            default -> "panda";
        };
    }

    private static boolean visiblePart(String id, VanillaMob mob, Element element) {
        String name = element.getName();
        if (id.equals("breeze") && "eyes".equals(name)) return false;
        if (mob instanceof ArmorStand stand) {
            if (stand.isInvisible() || stand.isMarker()) return false;
            if (!stand.isShowArms() && (name.equals("right_arm") || name.equals("left_arm"))) return false;
            if (stand.isNoBasePlate() && name.equals("base_plate")) return false;
        }
        if (id.equals("goat")) return !("left_horn".equals(name) && !mob.isHasLeftHorn())
                && !("right_horn".equals(name) && !mob.isHasRightHorn());
        if (switch (id) {
            case "pillager", "vindicator", "evoker", "illusioner" -> true;
            default -> false;
        }) {
            boolean separateArms = usesSeparateIllagerArms(id, mob);
            // left_shoulder is a CHILD of crossed arms, not a free arm.
            return separateArms ? !"arms".equals(name) && !"arms".equals(element.getParent())
                    : !"right_arm".equals(name) && !"left_arm".equals(name);
        }
        return true;
    }

    static boolean usesSeparateIllagerArms(String id, VanillaMob mob) {
        return id.equals("pillager") || mob.isAggressiveState();
    }

    private static Model bindTexture(Model model, Key texture) {
        return new Model(Map.of("0", new TextureVariable(new ResourcePath<>(texture))), model.getElements());
    }

    private static Model filterParts(Model model, Predicate<Element> include) {
        Element[] source = model.getElements();
        if (source == null) return model;
        ArrayList<Element> result = new ArrayList<>(source.length);
        for (Element element : source) if (element != null && include.test(element)) result.add(element.copy());
        return new Model(model.getTextures(), result.toArray(Element[]::new));
    }
}
