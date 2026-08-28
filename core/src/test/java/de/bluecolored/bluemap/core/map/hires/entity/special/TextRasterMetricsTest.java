/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires.entity.special;

import de.bluecolored.bluemap.core.resources.pack.resourcepack.font.MinecraftFont;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextRasterMetricsTest {

    @Test
    void advancesLinesUsingVanillaMetrics() {
        MinecraftFont font = MinecraftFont.missingOnly();
        var oneLine = SpecialEntityRenderUtil.renderText(font, "Text", 200, 0xffffffff, 0, false, 0);
        var twoLines = SpecialEntityRenderUtil.renderText(font, "Text\n文本", 200, 0xffffffff, 0, false, 0);

        assertEquals(10, oneLine.logicalHeight());
        assertEquals(20, twoLines.logicalHeight());
        assertEquals(oneLine.logicalHeight() * MinecraftFont.RASTER_SCALE, oneLine.image().getHeight());
        assertEquals(twoLines.logicalHeight() * MinecraftFont.RASTER_SCALE, twoLines.image().getHeight());
        assertTrue(oneLine.logicalWidth() <= 200);
        assertTrue(twoLines.logicalWidth() <= 200);
    }
}
