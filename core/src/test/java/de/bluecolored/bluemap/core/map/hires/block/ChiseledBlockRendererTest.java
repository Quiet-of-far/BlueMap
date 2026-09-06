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
package de.bluecolored.bluemap.core.map.hires.block;

import de.bluecolored.bluemap.core.util.Direction;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChiseledBlockRendererTest {

    @Test
    void generatedFacesHaveOutwardWindingForAllDirections() {
        for (Direction direction : Direction.values()) {
            float plane = direction == Direction.UP || direction == Direction.SOUTH || direction == Direction.EAST ? 1f : 0f;
            ChiseledBlockRenderer.Vec[] corners = ChiseledBlockRenderer.rectangleCorners(
                    direction, plane, 0.125f, 0.25f, 0.875f, 0.75f);

            ChiseledBlockRenderer.Vec normal = corners[1].minus(corners[0]).cross(corners[2].minus(corners[0]));
            var expected = direction.toVector();
            float dot = normal.x * expected.getX() + normal.y * expected.getY() + normal.z * expected.getZ();
            assertTrue(dot > 0f, direction + " face points inward");
        }
    }

    @Test
    void greedyMeshingCollapsesAFullBitFaceToOneRectangle() {
        int[] mask = new int[16 * 16];
        Arrays.fill(mask, 2);

        var rectangles = ChiseledBlockRenderer.mergeMask(mask);

        assertEquals(1, rectangles.size());
        assertEquals(new ChiseledBlockRenderer.Rectangle(2, 0, 0, 16, 16), rectangles.getFirst());
        assertTrue(Arrays.stream(mask).allMatch(value -> value == 0));
    }

    @Test
    void greedyMeshingNeverMergesDifferentMaterials() {
        int[] mask = new int[16 * 16];
        for (int b = 3; b < 7; b++) {
            for (int a = 2; a < 6; a++) mask[b * 16 + a] = a < 4 ? 1 : 2;
        }

        var rectangles = ChiseledBlockRenderer.mergeMask(mask);

        assertEquals(2, rectangles.size());
        assertEquals(new ChiseledBlockRenderer.Rectangle(1, 2, 3, 2, 4), rectangles.get(0));
        assertEquals(new ChiseledBlockRenderer.Rectangle(2, 4, 3, 2, 4), rectangles.get(1));
    }
}
