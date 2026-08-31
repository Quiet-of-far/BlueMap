/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.entities.renderer;

import com.flowpowered.math.vector.Vector2f;
import com.flowpowered.math.vector.Vector3d;
import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.ArrayTileModel;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.resources.pack.PackVersion;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Element;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class CustomResourceModelRendererTest {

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
    }

    @Test
    void missingModelIsSkippedWithoutChangingGeometry() {
        TestRenderer renderer = new TestRenderer(new ResourcePack(new PackVersion(34, 0)));
        ArrayTileModel model = new ArrayTileModel(1);

        assertDoesNotThrow(() -> renderer.renderMissing(TEST_ENTITY, new TileModelView(model)));
        assertEquals(0, model.size());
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

        Model resolve(Entity entity, String preferredPath, String fallbackPath) {
            return resolveModel(entity, preferredPath, fallbackPath);
        }

        void renderMissing(Entity entity, TileModelView model) {
            render(entity, null, null, TintColorProvider.NO_TINT, model);
        }
    }
}
