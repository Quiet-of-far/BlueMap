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
package de.bluecolored.bluemap.core.resources.pack.resourcepack;

import de.bluecolored.bluemap.core.util.Key;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourcePackTextureFilterTest {

    @Test
    void keepsNbtSelectedBannerAndPaintingTextures() {
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/banner/stripe_left")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/enchanting_table_book")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(new Key("custom", "entity/banner/logo")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(new Key("custom", "painting/poster")));
        assertFalse(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("block/stone")));
    }

    @Test
    void keepsVillagerTextureLayersForStaticEntityRendering() {
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/villager/villager")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/villager/type/plains")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/villager/profession/farmer")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/villager/profession_level/diamond")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/wandering_trader")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/zombie_villager/profession/farmer")));
    }

    @Test
    void keepsPersistentMobVariantAndOverlayTextures() {
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/wolf/wolf_snowy_tame")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/rabbit/toast")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/parrot/parrot_blue")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/panda/brown_panda")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/shulker/shulker_red")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/creeper/creeper_armor")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/projectiles/arrow")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/enderdragon/dragon_fireball")));
        assertTrue(ResourcePack.isDynamicallyReferencedTexture(Key.minecraft("entity/llama/spit")));
    }
}
