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
        entity.legacyFacing = 3;
        assertEquals(3, entity.getFacing());
        entity.facing = 2;
        assertEquals(2, entity.getFacing());
    }
}
