/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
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
