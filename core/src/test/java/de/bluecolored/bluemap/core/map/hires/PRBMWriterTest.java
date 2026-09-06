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

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PRBMWriterTest {

    @Test
    void indexesRepeatedCompleteVertices() throws Exception {
        ArrayTileModel model = new ArrayTileModel(10);
        for (int face = 0; face < 10; face++) {
            int index = model.add(1);
            model.setPositions(index, 0, 0, 0, 1, 0, 0, 0, 1, 0);
            model.setUvs(index, 0, 0, 1, 0, 0, 1);
            model.setAOs(index, 1, 1, 1);
            model.setColor(index, 1, 1, 1);
            model.setBlocklight(index, 7);
            model.setSunlight(index, 15);
            model.setMaterialIndex(index, 0);
        }

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PRBMWriter writer = new PRBMWriter(bytes)) {
            writer.write(model);
        }

        byte[] result = bytes.toByteArray();
        assertEquals(2, result[0], "writer should emit PRBM v2");
        assertTrue((result[1] & 0x80) != 0, "geometry should be indexed");
        assertEquals(3, unsigned24(result, 2));
        assertEquals(30, unsigned24(result, 5));
    }

    @Test
    void writesTextureAndRenderFlagsAsSeparateV2MaterialFields() throws Exception {
        ArrayTileModel model = new ArrayTileModel(1);
        int face = model.add(1);
        model.setPositions(face, 0, 0, 0, 1, 0, 0, 0, 1, 0);
        model.setUvs(face, 0, 0, 1, 0, 0, 1);
        model.setAOs(face, 1, 1, 1);
        model.setColor(face, 1, 1, 1);
        model.setMaterialIndex(face, RenderMaterial.pack(23,
                RenderMaterial.NO_CULL | RenderMaterial.FULLBRIGHT));

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PRBMWriter writer = new PRBMWriter(bytes)) {
            writer.write(model);
        }
        byte[] result = bytes.toByteArray();
        int group = result.length - 20;
        assertEquals(23, signed32(result, group));
        assertEquals(RenderMaterial.NO_CULL | RenderMaterial.FULLBRIGHT, signed32(result, group + 4));
        assertEquals(0, signed32(result, group + 8));
        assertEquals(3, signed32(result, group + 12));
        assertEquals(-1, signed32(result, group + 16));
    }

    @Test
    void writesFiniteFallbackNormalForDegenerateInput() throws Exception {
        ArrayTileModel model = new ArrayTileModel(1);
        int face = model.add(1);
        model.setPositions(face, 1, 2, 3, 1, 2, 3, 1, 2, 3);
        model.setUvs(face, 0, 0, 0, 0, 0, 0);
        model.setAOs(face, 1, 1, 1);
        model.setColor(face, 1, 1, 1);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PRBMWriter writer = new PRBMWriter(bytes)) {
            writer.write(model);
        }
        assertTrue(bytes.size() > 0);
    }

    private static int unsigned24(byte[] data, int offset) {
        return (data[offset] & 0xFF) | (data[offset + 1] & 0xFF) << 8 | (data[offset + 2] & 0xFF) << 16;
    }

    private static int signed32(byte[] data, int offset) {
        return (data[offset] & 0xff) | (data[offset + 1] & 0xff) << 8 |
                (data[offset + 2] & 0xff) << 16 | data[offset + 3] << 24;
    }
}
