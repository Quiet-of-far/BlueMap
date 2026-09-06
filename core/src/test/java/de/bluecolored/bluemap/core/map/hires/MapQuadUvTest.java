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
package de.bluecolored.bluemap.core.map.hires;

import de.bluecolored.bluemap.core.map.hires.entity.special.SpecialEntityRenderUtil;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MapQuadUvTest {

    @Test
    void reversesOnlyTheHorizontalMapTextureAxis() {
        ArrayTileModel model = new ArrayTileModel(4);
        TileModelView view = new TileModelView(model);

        SpecialEntityRenderUtil.addDoubleSidedQuadMirroredU(
                view, 0, -0.5f, -0.5f, 0.5f, 0.5f, 0f, 15, 15
        );

        assertEquals(4, model.size());
        assertArrayEquals(new float[]{1f, 1f, 0f, 1f, 0f, 0f},
                Arrays.copyOf(model.uv, 6), 0f);
    }

    @Test
    void backFacingTextKeepsAReadableHorizontalAxis() {
        ArrayTileModel model = new ArrayTileModel(2);
        TileModelView view = new TileModelView(model);

        SpecialEntityRenderUtil.addQuad(
                view, 0, -0.5f, -0.25f, 0.5f, 0.25f, 0f, 15, 15, true
        );

        // The first back-facing vertex is at maxX (screen-left for a viewer on
        // -Z) and therefore has U=0. Winding changes, text direction does not.
        assertArrayEquals(new float[]{0f, 1f, 1f, 1f, 1f, 0f},
                Arrays.copyOf(model.uv, 6), 0f);
    }
}
