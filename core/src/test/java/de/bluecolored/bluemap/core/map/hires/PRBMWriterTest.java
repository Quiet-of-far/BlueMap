/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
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
        assertTrue((result[1] & 0x80) != 0, "geometry should be indexed");
        assertEquals(3, unsigned24(result, 2));
        assertEquals(30, unsigned24(result, 5));
    }

    private static int unsigned24(byte[] data, int offset) {
        return (data[offset] & 0xFF) | (data[offset + 1] & 0xFF) << 8 | (data[offset + 2] & 0xFF) << 16;
    }
}
