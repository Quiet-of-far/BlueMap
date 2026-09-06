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
package de.bluecolored.bluemap.core.map.lowres;

import com.flowpowered.math.vector.Vector2i;
import de.bluecolored.bluemap.core.storage.GridStorage;
import de.bluecolored.bluemap.core.storage.ItemStorage;
import de.bluecolored.bluemap.core.storage.compression.CompressedInputStream;
import de.bluecolored.bluemap.core.util.Grid;
import de.bluecolored.bluemap.core.util.math.Color;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LowresLayerTest {

    @Test
    void transparentSamplesUseVoidHeightInHigherLod() throws IOException {
        MemoryGridStorage coarseStorage = new MemoryGridStorage();
        LowresLayer coarse = new LowresLayer(coarseStorage, new Grid(new Vector2i(2, 2)), 2, -65, 2, null);
        LowresLayer fine = new LowresLayer(new MemoryGridStorage(), new Grid(new Vector2i(2, 2)), 2, -65, 1, coarse);

        Color transparent = new Color().set(0, 0, 0, 0, true);
        for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++)
            fine.set(0, 0, x, z, transparent, 0, 0);

        fine.save();
        coarse.save();

        LowresTile tile = coarseStorage.readTile(0, 0, new Vector2i(2, 2));
        assertEquals(-65, tile.getHeight(0, 0));
        assertEquals(0, tile.getBlockLight(0, 0));
    }

    @Test
    void transparentSamplesDoNotPullVisibleHeightTowardZero() throws IOException {
        MemoryGridStorage coarseStorage = new MemoryGridStorage();
        LowresLayer coarse = new LowresLayer(coarseStorage, new Grid(new Vector2i(2, 2)), 2, -65, 2, null);
        LowresLayer fine = new LowresLayer(new MemoryGridStorage(), new Grid(new Vector2i(2, 2)), 2, -65, 1, coarse);

        Color transparent = new Color().set(0, 0, 0, 0, true);
        Color opaque = new Color().set(1, 1, 1, 1, true);
        fine.set(0, 0, 0, 0, opaque, -60, 12);
        fine.set(0, 0, 1, 0, transparent, 0, 0);
        fine.set(0, 0, 0, 1, transparent, 0, 0);
        fine.set(0, 0, 1, 1, transparent, 0, 0);

        fine.save();
        coarse.save();

        LowresTile tile = coarseStorage.readTile(0, 0, new Vector2i(2, 2));
        assertEquals(-60, tile.getHeight(0, 0));
        assertEquals(12, tile.getBlockLight(0, 0));
    }

    private static final class MemoryGridStorage implements GridStorage {
        private final Map<Long, byte[]> data = new HashMap<>();

        @Override
        public OutputStream write(int x, int z) {
            return new ByteArrayOutputStream() {
                @Override
                public void close() throws IOException {
                    super.close();
                    data.put(key(x, z), toByteArray());
                }
            };
        }

        LowresTile readTile(int x, int z, Vector2i size) throws IOException {
            return new LowresTile(size, new ByteArrayInputStream(data.get(key(x, z))));
        }

        @Override public CompressedInputStream read(int x, int z) { return null; }
        @Override public void delete(int x, int z) { data.remove(key(x, z)); }
        @Override public boolean exists(int x, int z) { return data.containsKey(key(x, z)); }
        @Override public ItemStorage cell(int x, int z) { return new GridStorageCell(this, x, z); }
        @Override public Stream<Cell> stream() { return Stream.empty(); }
        @Override public boolean isClosed() { return false; }

        private static long key(int x, int z) {
            return ((long) x << 32) ^ (z & 0xffffffffL);
        }
    }
}
