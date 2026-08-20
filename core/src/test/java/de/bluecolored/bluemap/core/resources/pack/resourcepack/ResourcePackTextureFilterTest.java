/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.resources.pack.resourcepack;

import de.bluecolored.bluemap.core.util.Key;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourcePackTextureFilterTest {

    @Test
    void keepsNbtSelectedBannerAndPaintingTextures() {
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/banner/stripe_left")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(new Key("custom", "entity/banner/logo")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(new Key("custom", "painting/poster")));
        assertFalse(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("block/stone")));
    }
}
