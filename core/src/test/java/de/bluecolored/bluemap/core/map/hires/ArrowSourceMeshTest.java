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

import de.bluecolored.bluemap.entities.renderer.StaticProjectileRenderer;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ArrowSourceMeshTest {
    @Test void sourceAtlasAndLengthAreNotBillboardQuads() {
        ArrayTileModel tile = new ArrayTileModel(12);
        // yaw=90 removes the outer yaw rotation; arrow shaft is then X aligned.
        StaticProjectileRenderer.addArrow(new TileModelView(tile), 7, 15, 3, 90, 0);
        assertEquals(12, tile.size());
        float min = Float.POSITIVE_INFINITY, max = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < tile.size()*9; i += 3) {
            min = Math.min(min, tile.position[i]); max = Math.max(max, tile.position[i]);
        }
        assertEquals(-.675f, min, 1e-5f); // (-8 - 4) * .05625
        assertEquals(.225f, max, 1e-5f); // (8 - 4) * .05625
        for (int i = 0; i < tile.size()*6; i += 2) {
            assertTrue(tile.uv[i] >= 0 && tile.uv[i] <= .5f);
            assertTrue(tile.uv[i+1] >= 0 && tile.uv[i+1] <= .3125f);
        }
    }

    @Test void savedPitchRotatesTheShaftVertically() {
        ArrayTileModel tile = new ArrayTileModel(12);
        StaticProjectileRenderer.addArrow(new TileModelView(tile), 7, 15, 3, 90, 90);
        float min = Float.POSITIVE_INFINITY, max = Float.NEGATIVE_INFINITY;
        for (int i = 1; i < tile.size()*9; i += 3) {
            min = Math.min(min, tile.position[i]); max = Math.max(max, tile.position[i]);
        }
        assertEquals(.9f, max-min, 1e-5f);
    }
}
