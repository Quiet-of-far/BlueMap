/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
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

        boolean wandering = entity.getId().equals(Key.minecraft("wandering_trader"));
        boolean zombie = entity instanceof ZombieVillager;
        Key texture = wandering
                ? Key.minecraft("entity/wandering_trader")
                : composeVillagerTexture(villager, zombie ? "zombie_villager" : "villager");
        Model model = (wandering ? WANDERING_MODEL : zombie ? ZOMBIE_MODEL : MODEL)
                .getResource(getModelProvider());

        if (texture == null) {
            // Keep the model visible when a custom/resource-pack texture is
            // incomplete. CustomResourceModelRenderer will issue the precise
            // missing-face warning and skip only affected faces.
            super.render(entity, block, model, TintColorProvider.NO_TINT, tileModel);
        } else {
            // The generated model is bound to the base texture.  Replace that
            // binding for villagers so the composed profession/type image is
            // actually selected (texture overrides intentionally only win
            // when a model binding is missing for legacy entity renderers).
            Model texturedModel = wandering || model == null ? model : withTexture(model, texture);
            super.render(entity, block, texturedModel, TintColorProvider.NO_TINT, tileModel);
        }

        // LivingEntityRenderer applies these vanilla model scales around the
        // feet pivot (the generated model is authored in 1/16-block pixels).
        float modelScale = villager.getAge() < 0 ? 0.46875f : 0.9375f;
        tileModel.scale(modelScale, modelScale, modelScale);
        if (part.isTransformed()) tileModel.transform(part.getTransformMatrix());
    }

    private static Model withTexture(Model model, Key texture) {
        Element[] source = model.getElements();
        Element[] elements = null;
        if (source != null) {
            elements = new Element[source.length];
            for (int i = 0; i < source.length; i++) {
                if (source[i] != null) elements[i] = source[i].copy();
            }
        }
        return new Model(Map.of("0", new TextureVariable(new ResourcePath<>(texture))), elements);
    }

    private Key composeVillagerTexture(Villager villager, String root) {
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
        String cacheKey = root + '/' + type + '/' + profession + '/' + level;
        Key cached = composedTextures.get(cacheKey);
        if (cached != null) return cached;
        Key created = createComposite(root, type, profession, level);
        if (created != null) composedTextures.putIfAbsent(cacheKey, created);
        return created;
    }

    private Key createComposite(String root, String type, String profession, int level) {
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

            drawLayer(graphics, Key.minecraft("entity/" + root + "/type/" + type), width, height);
            if (!"none".equals(profession) && !"nitwit".equals(profession)) {
                drawLayer(graphics, Key.minecraft("entity/" + root + "/profession/" + profession), width, height);
                drawLayer(graphics, Key.minecraft("entity/" + root + "/profession_level/" + levelName(level)), width, height);
            } else if ("nitwit".equals(profession)) {
                drawLayer(graphics, Key.minecraft("entity/" + root + "/profession/nitwit"), width, height);
            }
            graphics.dispose();
            return de.bluecolored.bluemap.core.map.hires.entity.special.SpecialEntityRenderUtil
                    .registerTextureKey(getTextureGallery(), "villager", result);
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
}
