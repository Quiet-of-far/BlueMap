/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires.block;

import de.bluecolored.bluemap.core.util.Key;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
    void rotatesStandingAndWallDecorationsFromBlockState() {
        assertEquals(90f, BlockEntityOverlayRenderer.decorationRotation(Map.of("rotation", "4"), false));
        assertEquals(180f, BlockEntityOverlayRenderer.decorationRotation(Map.of("facing", "north"), true));
        assertEquals(90f, BlockEntityOverlayRenderer.decorationRotation(Map.of("facing", "west"), true));
        assertEquals(-90f, BlockEntityOverlayRenderer.decorationRotation(Map.of("facing", "east"), true));
    }
}
