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
package de.bluecolored.bluemap.core.world.mca.blockentity;

import de.bluecolored.bluemap.core.world.BlockState;

import java.util.List;

/**
 * The compact 16^3 state storage used by Chisels & Bits blocks.
 *
 * <p>The array order intentionally matches Chisels & Bits:
 * {@code x * 16 * 16 + y * 16 + z}.</p>
 */
public final class ChiseledBlockData {

    public static final int SIZE = 16;
    public static final int ENTRY_COUNT = SIZE * SIZE * SIZE;

    private final List<Material> palette;
    private final int[] entries;

    ChiseledBlockData(List<Material> palette, int[] entries) {
        this.palette = List.copyOf(palette);
        this.entries = entries.clone();
    }

    public Material get(int x, int y, int z) {
        if (x < 0 || x >= SIZE || y < 0 || y >= SIZE || z < 0 || z >= SIZE)
            return Material.AIR;

        int paletteIndex = getPaletteIndex(x, y, z);
        return palette.isEmpty() ? Material.AIR : palette.get(paletteIndex);
    }

    public int getPaletteIndex(int x, int y, int z) {
        if (x < 0 || x >= SIZE || y < 0 || y >= SIZE || z < 0 || z >= SIZE || palette.isEmpty())
            return 0;
        int paletteIndex = entries[index(x, y, z)];
        return paletteIndex < 0 || paletteIndex >= palette.size() ? 0 : paletteIndex;
    }

    public List<Material> getPalette() {
        return palette;
    }

    public int[] getEntries() {
        return entries.clone();
    }

    public static int index(int x, int y, int z) {
        return x * SIZE * SIZE + y * SIZE + z;
    }

    public record Material(BlockState blockState, boolean hasVariant) {
        public static final Material AIR = new Material(BlockState.AIR, false);

        public boolean isAir() {
            return blockState.isAir();
        }
    }
}
