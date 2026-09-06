/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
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
