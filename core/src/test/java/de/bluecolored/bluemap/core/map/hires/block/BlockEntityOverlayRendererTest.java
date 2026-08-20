/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires.block;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BlockEntityOverlayRendererTest {

    @Test
    void extractsStandingAndWallBannerBaseColors() {
        assertEquals("white", BlockEntityOverlayRenderer.bannerBaseName("white_banner"));
        assertEquals("light_blue", BlockEntityOverlayRenderer.bannerBaseName("light_blue_wall_banner"));
    }
}
