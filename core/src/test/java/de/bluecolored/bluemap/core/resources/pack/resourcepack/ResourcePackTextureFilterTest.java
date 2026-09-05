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
