/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires.entity.special;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemFrameRendererTest {

    @Test
    void rotatesFilledMapsInQuarterTurns() {
        assertEquals(0f, ItemFrameRenderer.mapRotationDegrees((byte) 0));
        assertEquals(90f, ItemFrameRenderer.mapRotationDegrees((byte) 1));
        assertEquals(180f, ItemFrameRenderer.mapRotationDegrees((byte) 2));
        assertEquals(270f, ItemFrameRenderer.mapRotationDegrees((byte) 7));
    }
}
