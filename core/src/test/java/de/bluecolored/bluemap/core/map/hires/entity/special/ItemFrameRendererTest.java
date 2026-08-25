/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires.entity.special;

import de.bluecolored.bluemap.core.map.hires.ArrayTileModel;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemFrameRendererTest {

    @Test
    void rotatesFilledMapsInQuarterTurns() {
        assertEquals(0f, ItemFrameRenderer.mapRotationDegrees((byte) 0));
        assertEquals(90f, ItemFrameRenderer.mapRotationDegrees((byte) 1));
        assertEquals(180f, ItemFrameRenderer.mapRotationDegrees((byte) 2));
        assertEquals(270f, ItemFrameRenderer.mapRotationDegrees((byte) 7));
    }

    @Test
    void pointsEveryAttachedFaceAwayFromItsSupportingBlock() throws Exception {
        float[][] expected = {
                {0f, -1f, 0f}, {0f, 1f, 0f}, {0f, 0f, -1f},
                {0f, 0f, 1f}, {-1f, 0f, 0f}, {1f, 0f, 0f}
        };
        for (byte facing = 0; facing < expected.length; facing++) {
            ArrayTileModel model = new ArrayTileModel(4);
            TileModelView view = new TileModelView(model);
            SpecialEntityRenderUtil.addDoubleSidedQuad(view, 0, -0.5f, -0.5f, 0.5f, 0.5f,
                    -1f, 15, 15);
            ItemFrameRenderer.orient(view, facing);

            float[] positions = positions(model);
            float[] center = new float[3];
            for (int vertex = 0; vertex < 6; vertex++)
                for (int axis = 0; axis < 3; axis++) center[axis] += positions[vertex * 3 + axis] / 6f;
            assertArrayEquals(expected[facing], center, 0.0001f, "facing=" + facing);
        }
    }

    private static float[] positions(ArrayTileModel model) throws Exception {
        Field field = ArrayTileModel.class.getDeclaredField("position");
        field.setAccessible(true);
        return (float[]) field.get(model);
    }
}
