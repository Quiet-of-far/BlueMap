/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires.entity.special;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextRasterMetricsTest {

    @Test
    void advancesLinesUsingVanillaMetrics() {
        var oneLine = SpecialEntityRenderUtil.renderText("Text", 200, 0xffffffff, 0, false, 0);
        var twoLines = SpecialEntityRenderUtil.renderText("Text\n文本", 200, 0xffffffff, 0, false, 0);

        assertEquals(10, oneLine.getHeight());
        assertEquals(20, twoLines.getHeight());
        assertTrue(oneLine.getWidth() <= 200);
        assertTrue(twoLines.getWidth() <= 200);
    }
}
