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

import de.bluecolored.bluemap.core.logger.Logger;
import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.RenderSettings;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.entitystate.Part;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Element;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.TextureVariable;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.Texture;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.VillagerHat;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.entities.entity.Villager;
import de.bluecolored.bluemap.entities.entity.ZombieVillager;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/** Renders the static villager model with the vanilla texture layers. */
public class VillagerRenderer extends CustomResourceModelRenderer {

    private static final ResourcePath<Model> MODEL = new ResourcePath<>(
            Key.MINECRAFT_NAMESPACE, "entity/generated/villager"
    );
    private static final ResourcePath<Model> WANDERING_MODEL = new ResourcePath<>(
            Key.MINECRAFT_NAMESPACE, "entity/generated/wandering_trader"
    );
    private static final ResourcePath<Model> ZOMBIE_MODEL = new ResourcePath<>(
            Key.MINECRAFT_NAMESPACE, "entity/generated/zombie_villager"
    );
    private static final Set<String> TYPES = Set.of("plains", "desert", "jungle", "savanna", "snow", "swamp", "taiga");
    private static final Set<String> PROFESSIONS = Set.of(
            "none", "armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman", "fletcher",
            "leatherworker", "librarian", "mason", "shepherd", "toolsmith", "weaponsmith", "nitwit"
    );
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private final Map<String, Key> composedTextures = new ConcurrentHashMap<>();

    public VillagerRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings renderSettings) {
        super(resourcePack, textureGallery, renderSettings);
    }

    @Override
    public void render(Entity entity, BlockNeighborhood block, Part part, TileModelView tileModel) {
        if (!(entity instanceof Villager villager)) return;
        int entityStart = tileModel.getTileModel().size();

        boolean wandering = entity.getId().equals(Key.minecraft("wandering_trader"));
        boolean zombie = entity instanceof ZombieVillager;
        Model model = (wandering ? WANDERING_MODEL : zombie ? ZOMBIE_MODEL : MODEL)
                .getResource(getModelProvider());

        if (wandering) {
            super.render(entity, block, model, TintColorProvider.NO_TINT, tileModel);
        } else {
            String root = zombie ? "zombie_villager" : "villager";
            VillagerLayers layers = resolveLayers(villager, root);
            Key bodyTexture = composeVillagerTexture(layers, false);
            Key hatTexture = composeVillagerTexture(layers, true);
            if (bodyTexture != null) {
                super.render(entity, block, withTexture(model, bodyTexture, element -> !isHat(element)),
                        TintColorProvider.NO_TINT, tileModel);
            } else {
                super.render(entity, block, filteredModel(model, element -> !isHat(element)),
                        TintColorProvider.NO_TINT, tileModel);
            }
            if (hatTexture != null) {
                super.render(entity, block, withTexture(model, hatTexture, VillagerRenderer::isHat),
                        TintColorProvider.NO_TINT, tileModel);
            }
        }

        if (model == null) {
            // Keep the model visible when a custom/resource-pack texture is
            // incomplete. CustomResourceModelRenderer will issue the precise
            // missing-face warning and skip only affected faces.
            return;
        }

        // LivingEntityRenderer applies these vanilla model scales around the
        // feet pivot (the generated model is authored in 1/16-block pixels).
        float modelScale = villager.getAge() < 0 ? 0.46875f : 0.9375f;
        tileModel.initialize(entityStart).scale(modelScale, modelScale, modelScale);
        if (part.isTransformed()) tileModel.transform(part.getTransformMatrix());
    }

    private static boolean isHat(Element element) {
        return "hat".equals(element.getName()) || "hat_rim".equals(element.getName())
                || "hat".equals(element.getVisibilityGroup());
    }

    private static Model withTexture(Model model, Key texture, Predicate<Element> include) {
        Model filtered = filteredModel(model, include);
        return filtered == null ? null : new Model(
                Map.of("0", new TextureVariable(new ResourcePath<>(texture))), filtered.getElements()
        );
    }

    private static Model filteredModel(Model model, Predicate<Element> include) {
        if (model == null) return null;
        Element[] source = model.getElements();
        if (source == null) return new Model(model.getTextures(), (Element[]) null);
        java.util.ArrayList<Element> elements = new java.util.ArrayList<>(source.length);
        for (Element element : source) {
            if (element != null && include.test(element)) elements.add(element.copy());
        }
        return new Model(model.getTextures(), elements.toArray(Element[]::new));
    }

    private VillagerLayers resolveLayers(Villager villager, String root) {
        String type = villager.getTypeName();
        if (!TYPES.contains(type)) {
            warn("villager-type-" + type, "Unknown villager type '%s'; using plains.".formatted(type));
            type = "plains";
        }
        String profession = villager.getProfessionName();
        if (!PROFESSIONS.contains(profession)) {
            warn("villager-profession-" + profession, "Unknown villager profession '%s'; using none.".formatted(profession));
            profession = "none";
        }
        int level = villager.getVillagerLevel();
        boolean adult = villager.getAge() >= 0;
        Key typeKey = Key.minecraft("entity/" + root + "/type/" + type);
        Key professionKey = "none".equals(profession) || !adult ? null
                : Key.minecraft("entity/" + root + "/profession/" + profession);
        Key levelKey = professionKey == null || "nitwit".equals(profession) ? null
                : Key.minecraft("entity/" + root + "/profession_level/" + levelName(level));

        VillagerHat typeHat = hatMode(typeKey);
        VillagerHat professionHat = professionKey == null ? VillagerHat.NONE : hatMode(professionKey);
        // Exact VillagerProfessionLayer rule: a type hat remains visible when the
        // profession has no hat, or has a partial hat unless the type hat is full.
        boolean renderTypeHat = shouldRenderTypeHat(typeHat, professionHat);
        return new VillagerLayers(root, type, profession, level, typeKey, professionKey, levelKey, renderTypeHat);
    }

    private VillagerHat hatMode(Key key) {
        Texture texture = getTextureGallery().getTexture(key);
        return texture == null ? VillagerHat.NONE : texture.getVillagerHat();
    }

    static boolean shouldRenderTypeHat(VillagerHat typeHat, VillagerHat professionHat) {
        return professionHat == VillagerHat.NONE
                || professionHat == VillagerHat.PARTIAL && typeHat != VillagerHat.FULL;
    }

    private Key composeVillagerTexture(VillagerLayers layers, boolean hatOnly) {
        String cacheKey = layers.root + '/' + layers.type + '/' + layers.profession + '/' + layers.level
                + '/' + (hatOnly ? "hat-" + layers.renderTypeHat : "body");
        Key cached = composedTextures.get(cacheKey);
        if (cached != null) return cached;
        Key created = createComposite(layers, hatOnly);
        if (created != null) composedTextures.putIfAbsent(cacheKey, created);
        return created;
    }

    private Key createComposite(VillagerLayers layers, boolean hatOnly) {
        String root = layers.root;
        Key baseKey = Key.minecraft("entity/" + root + "/" + root);
        Texture baseTexture = getTextureGallery().getTexture(baseKey);
        if (baseTexture == null) return null;

        try {
            BufferedImage base = baseTexture.getTextureImage();
            int width = base.getWidth();
            int height = base.getHeight();
            BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = result.createGraphics();
            graphics.setComposite(AlphaComposite.Src);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            graphics.drawImage(base, 0, 0, width, height, null);
            graphics.setComposite(AlphaComposite.SrcOver);

            if (!hatOnly || layers.renderTypeHat) drawLayer(graphics, layers.typeKey, width, height);
            if (layers.professionKey != null) drawLayer(graphics, layers.professionKey, width, height);
            if (layers.levelKey != null) drawLayer(graphics, layers.levelKey, width, height);
            graphics.dispose();
            return de.bluecolored.bluemap.core.map.hires.entity.special.SpecialEntityRenderUtil
                    .registerTextureKey(getTextureGallery(), hatOnly ? "villager-hat" : "villager-body", result);
        } catch (Exception exception) {
            warn("villager-texture-compose", "Could not compose villager texture: " + exception.getMessage());
            return null;
        }
    }

    private void drawLayer(Graphics2D graphics, Key key, int width, int height) {
        Texture texture = getTextureGallery().getTexture(key);
        if (texture == null) {
            warn("missing-villager-layer-" + key.getFormatted(), "Villager texture layer '%s' is missing.".formatted(key.getFormatted()));
            return;
        }
        try {
            BufferedImage layer = texture.getTextureImage();
            graphics.drawImage(layer, 0, 0, width, height, null);
        } catch (Exception exception) {
            warn("invalid-villager-layer-" + key.getFormatted(), "Could not read villager texture layer '%s'.".formatted(key.getFormatted()));
        }
    }

    private static String levelName(int level) {
        return switch (Math.max(1, Math.min(5, level))) {
            case 2 -> "iron";
            case 3 -> "gold";
            case 4 -> "emerald";
            case 5 -> "diamond";
            default -> "stone";
        };
    }

    private static void warn(String key, String message) {
        if (WARNED.add(key)) Logger.global.noFloodWarning("villager-" + key, message);
    }

    private record VillagerLayers(
            String root, String type, String profession, int level,
            Key typeKey, Key professionKey, Key levelKey, boolean renderTypeHat
    ) {}
}
