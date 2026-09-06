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

import com.flowpowered.math.vector.Vector2f;
import com.flowpowered.math.vector.Vector3d;
import com.flowpowered.math.vector.Vector3f;
import com.flowpowered.math.vector.Vector4f;
import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.ArrayTileModel;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.PackVersion;
import de.bluecolored.bluemap.core.resources.pack.ResourcePool;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Element;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Face;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.TextureVariable;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.Texture;
import de.bluecolored.bluemap.core.util.Direction;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomResourceModelRendererTest {

    private static final Key
            LEGACY_TEXTURE = Key.minecraft("entity/pig/pig"),
            MODERN_TEXTURE = Key.minecraft("entity/pig/temperate_pig"),
            OTHER_TEXTURE = Key.minecraft("entity/cat/tabby");

    @Test
    void buildsLegacyAndVariantAgeModelPaths() {
        assertEquals("entity/pig/adult",
                CustomResourceModelRenderer.ageVariantModelPath("entity/pig/", 0, ""));
        assertEquals("entity/chicken/baby",
                CustomResourceModelRenderer.ageVariantModelPath("entity/chicken/", -1, null));
        assertEquals("entity/cow/adult_warm",
                CustomResourceModelRenderer.ageVariantModelPath("entity/cow/", 0, "warm"));
    }

    @Test
    void resolvesPreferredModelAndFallsBackToBaseModel() {
        ResourcePack pack = new ResourcePack(new PackVersion(34, 0));
        Model base = new Model(new Element[0]);
        Model warm = new Model(new Element[0]);
        pack.getModels().put(new Key("minecraft:entity/pig/adult"), base);
        pack.getModels().put(new Key("minecraft:entity/pig/adult_warm"), warm);
        TestRenderer renderer = new TestRenderer(pack);

        assertSame(warm, renderer.resolve(TEST_ENTITY,
                "entity/pig/adult_warm", "entity/pig/adult"));
        assertSame(base, renderer.resolve(TEST_ENTITY,
                "entity/pig/adult_unknown", "entity/pig/adult"));
        assertNull(renderer.resolve(TEST_ENTITY, "entity/pig/unknown", null));
    }

    @Test
    void missingModelIsSkippedWithoutChangingGeometry() {
        TestRenderer renderer = new TestRenderer(new ResourcePack(new PackVersion(34, 0)));
        ArrayTileModel model = new ArrayTileModel(1);

        assertDoesNotThrow(() -> renderer.renderMissing(TEST_ENTITY, new TileModelView(model)));
        assertEquals(0, model.size());
    }

    @Test
    void textureOverrideUsedWhenModelBindingIsUnbound() {
        TextureGallery gallery = galleryWith(LEGACY_TEXTURE);
        TestRenderer renderer = new TestRenderer(new ResourcePack(new PackVersion(34, 0)), gallery);

        Model model = modelWithTextures(Map.of()); // base models have no texture binding
        TextureVariable variable = new TextureVariable("0");

        ResourcePath<Texture> resolved = renderer.resolveTexture(model, variable, overrides());
        assertTrue(gallery.contains(resolved), "expected the legacy override to be picked");
    }

    @Test
    void textureOverrideUsedWhenBoundTextureIsMissingFromPack() {
        // chicken base models bind the modern (post-1.21.5) texture that old packs don't have
        TextureGallery gallery = galleryWith(LEGACY_TEXTURE);
        TestRenderer renderer = new TestRenderer(new ResourcePack(new PackVersion(34, 0)), gallery);

        Model model = modelWithTextures(Map.of("0", new TextureVariable(
                new ResourcePath<>(MODERN_TEXTURE))));
        TextureVariable variable = new TextureVariable("0");

        ResourcePath<Texture> resolved = renderer.resolveTexture(model, variable, overrides());
        assertTrue(gallery.contains(resolved), "expected the legacy override to replace the missing texture");
    }

    @Test
    void ownBindingWinsWhenTextureExists() {
        TextureGallery gallery = galleryWith(OTHER_TEXTURE);
        TestRenderer renderer = new TestRenderer(new ResourcePack(new PackVersion(34, 0)), gallery);

        Model model = modelWithTextures(Map.of("0", new TextureVariable(
                new ResourcePath<>(OTHER_TEXTURE))));
        TextureVariable variable = new TextureVariable("0");

        ResourcePath<Texture> resolved = renderer.resolveTexture(model, variable, overrides());
        assertEquals(OTHER_TEXTURE.getFormatted(), resolved.getFormatted());
    }

    @Test
    void unresolvableTextureStaysUnresolved() {
        TextureGallery gallery = galleryWith(OTHER_TEXTURE);
        TestRenderer renderer = new TestRenderer(new ResourcePack(new PackVersion(34, 0)), gallery);

        Model model = modelWithTextures(Map.of());
        TextureVariable variable = new TextureVariable("0");

        assertNull(renderer.resolveTexture(model, variable, null));
        // no existing override candidate either
        assertNull(renderer.resolveTexture(model, variable, overrides()));
    }

    private static Map<String, List<Key>> overrides() {
        return Map.of("0", List.of(LEGACY_TEXTURE, MODERN_TEXTURE));
    }

    private static TextureGallery galleryWith(Key... textures) {
        TextureGallery gallery = new TextureGallery();
        ResourcePool<Texture> pool = new ResourcePool<>();
        for (Key key : textures) {
            try {
                pool.put(key, Texture.from(key, new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB)));
            } catch (Exception e) {
                throw new AssertionError(e);
            }
        }
        gallery.setSource(pool);
        return gallery;
    }

    private static Model modelWithTextures(Map<String, TextureVariable> textures) {
        Face face = new Face(new Vector4f(0, 0, 1, 1), new TextureVariable("0"));
        Element element = new Element(
                Vector3f.ZERO, new Vector3f(1, 1, 1),
                Map.of(Direction.NORTH, face)
        );
        return new Model(textures, element);
    }

    private static final Entity TEST_ENTITY = new Entity() {
        @Override public Key getId() { return Key.minecraft("pig"); }
        @Override public UUID getUuid() { return new UUID(0, 0); }
        @Override public Object getCustomName() { return null; }
        @Override public boolean isCustomNameVisible() { return false; }
        @Override public Vector3d getPos() { return Vector3d.ZERO; }
        @Override public Vector3d getMotion() { return Vector3d.ZERO; }
        @Override public Vector2f getRotation() { return Vector2f.ZERO; }
    };

    private static class TestRenderer extends CustomResourceModelRenderer {
        TestRenderer(ResourcePack pack) {
            super(pack, new TextureGallery(), null);
        }

        TestRenderer(ResourcePack pack, TextureGallery gallery) {
            super(pack, gallery, null);
        }

        Model resolve(Entity entity, String preferredPath, String fallbackPath) {
            return resolveModel(entity, preferredPath, fallbackPath);
        }

        ResourcePath<Texture> resolveTexture(Model model, TextureVariable variable,
                                             Map<String, List<Key>> overrides) {
            return resolveTexturePath(model, variable, overrides);
        }

        void renderMissing(Entity entity, TileModelView model) {
            render(entity, null, null, TintColorProvider.NO_TINT, model);
        }
    }
}
