/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.core.resources.pack.resourcepack.texture;

/** Vanilla villager layer metadata from {@code texture.png.mcmeta}. */
public enum VillagerHat {
    NONE,
    PARTIAL,
    FULL;

    public static VillagerHat parse(String value) {
        if (value == null) return NONE;
        try {
            return valueOf(value.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return NONE;
        }
    }
}
