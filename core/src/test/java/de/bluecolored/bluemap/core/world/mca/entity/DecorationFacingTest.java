/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.world.mca.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DecorationFacingTest {

    @Test
    void acceptsLegacyAndLowercaseItemFrameFacing() {
        ItemFrameEntity entity = new ItemFrameEntity();
        entity.legacyFacing = 4;
        assertEquals(4, entity.getFacing());
        entity.facing = 5;
        assertEquals(5, entity.getFacing());
    }

    @Test
    void acceptsLegacyAndLowercasePaintingFacing() {
        PaintingEntity entity = new PaintingEntity();
        for (byte legacy = 2; legacy <= 5; legacy++) {
            entity.legacyFacing = legacy;
            entity.facing = Byte.MIN_VALUE;
            assertEquals(legacy, entity.getFacing());
        }

        byte[] normalized = {3, 4, 2, 5};
        for (byte modern = 0; modern < normalized.length; modern++) {
            entity.facing = modern;
            assertEquals(normalized[modern], entity.getFacing());
        }
    }
}
