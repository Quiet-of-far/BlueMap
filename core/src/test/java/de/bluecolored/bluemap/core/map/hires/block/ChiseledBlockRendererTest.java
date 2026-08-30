/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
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
