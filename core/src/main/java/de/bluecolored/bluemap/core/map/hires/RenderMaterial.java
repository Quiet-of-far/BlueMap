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

/** Compact per-draw render state stored in PRBM v2 material groups. */
public final class RenderMaterial {
    public static final int NO_CULL = 1;
    public static final int TRANSLUCENT = 1 << 1;
    public static final int ADDITIVE = 1 << 2;
    public static final int FULLBRIGHT = 1 << 3;
    public static final int NO_DEPTH_WRITE = 1 << 4;

    private static final int TEXTURE_MASK = 0x00ff_ffff;

    private RenderMaterial() {}

    public static int pack(int textureIndex, int flags) {
        if ((textureIndex & ~TEXTURE_MASK) != 0) throw new IllegalArgumentException("Texture index exceeds PRBM v2 range");
        return textureIndex | (flags & 0xff) << 24;
    }

    public static int textureIndex(int packed) {
        return packed & TEXTURE_MASK;
    }

    public static int flags(int packed) {
        return packed >>> 24;
    }
}
