/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.common.config;

import de.bluecolored.bluemap.core.map.hires.RenderSettings;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapConfigTest {

    @Test
    void exposesTheConfiguredCaveCullingValueThroughRenderSettings() {
        MapConfig config = new MapConfig();
        RenderSettings settings = config;
        assertTrue(settings.isCaveCullingEnabled());

        config.setCaveCulling(false);

        assertFalse(settings.isCaveCullingEnabled());
    }
}
