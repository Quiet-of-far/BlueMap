/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires.block;

import de.bluecolored.bluemap.core.map.hires.ArrayTileModel;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.util.Key;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockEntityOverlayRendererTest {

    @Test
    void extractsStandingAndWallBannerBaseColors() {
        assertEquals("white", BlockEntityOverlayRenderer.bannerBaseName("white_banner"));
        assertEquals("light_blue", BlockEntityOverlayRenderer.bannerBaseName("light_blue_wall_banner"));
    }

    @Test
    void preservesCustomBannerPatternNamespaces() {
        assertEquals(new Key("example", "crest"),
                BlockEntityOverlayRenderer.patternAsset(Map.of("asset_id", "example:crest")));
        assertEquals(Key.minecraft("stripe_bottom"), BlockEntityOverlayRenderer.patternAsset("bs"));
    }

    @Test
    void onlyOverridesTintedBannerClothWhenAPatternMaterialExists() {
        assertFalse(ResourceModelRenderer.usesBannerMaterial(-1, 0));
        assertFalse(ResourceModelRenderer.usesBannerMaterial(12, -1));
        assertTrue(ResourceModelRenderer.usesBannerMaterial(12, 0));
    }

    @Test
    void enchantingTableBookHasCoversPagesAndASeam() {
        ArrayTileModel tileModel = new ArrayTileModel(60);

        BlockEntityOverlayRenderer.addEnchantingBook(new TileModelView(tileModel), 7, 12, 9);

        assertEquals(60, tileModel.size());
    }
}
