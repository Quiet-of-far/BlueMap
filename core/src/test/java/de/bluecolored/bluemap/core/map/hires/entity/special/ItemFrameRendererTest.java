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
package de.bluecolored.bluemap.core.map.hires.entity.special;

import de.bluecolored.bluemap.core.map.hires.ArrayTileModel;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.util.Key;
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
    void rotatesOrdinaryItemsInEighthTurns() {
        assertEquals(0f, ItemFrameRenderer.itemRotationDegrees((byte) 0));
        assertEquals(45f, ItemFrameRenderer.itemRotationDegrees((byte) 1));
        assertEquals(315f, ItemFrameRenderer.itemRotationDegrees((byte) 7));
        assertEquals(0f, ItemFrameRenderer.itemRotationDegrees((byte) 8));
    }

    @Test
    void usesVanillaFrameModelsForTypeAndContents() {
        assertEquals(new ResourcePath<Model>("minecraft:block/item_frame"),
                ItemFrameRenderer.frameModel(Key.minecraft("item_frame"), false));
        assertEquals(new ResourcePath<Model>("minecraft:block/item_frame_map"),
                ItemFrameRenderer.frameModel(Key.minecraft("item_frame"), true));
        assertEquals(new ResourcePath<Model>("minecraft:block/glow_item_frame"),
                ItemFrameRenderer.frameModel(Key.minecraft("glow_item_frame"), false));
        assertEquals(new ResourcePath<Model>("minecraft:block/glow_item_frame_map"),
                ItemFrameRenderer.frameModel(Key.minecraft("glow_item_frame"), true));
    }

    @Test
    void placesInvisibleMapsOnTheAttachmentPlane() {
        assertEquals(0f, ItemFrameRenderer.mapDepth(true));
        assertEquals(-1.01f / 16f, ItemFrameRenderer.mapDepth(false));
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
