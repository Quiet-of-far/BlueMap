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
package de.bluecolored.bluemap.core.world.mca.entity;

import de.bluecolored.bluenbt.NBTName;
import lombok.Getter;

@Getter
@SuppressWarnings("FieldMayBeFinal")
public class PaintingEntity extends MCAEntity {
    @NBTName("Motive") Object motive;
    Object variant;
    @NBTName("Facing") byte legacyFacing = Byte.MIN_VALUE;
    byte facing = Byte.MIN_VALUE;

    public byte getFacing() {
        if (facing != Byte.MIN_VALUE) {
            // Since 1.21.5 paintings use the horizontal-direction index rather
            // than the six-direction entity Facing index.
            return switch (facing) {
                case 0 -> 3; // south
                case 1 -> 4; // west
                case 2 -> 2; // north
                case 3 -> 5; // east
                default -> 2;
            };
        }
        if (legacyFacing != Byte.MIN_VALUE) return legacyFacing;
        return 2;
    }

    public String variantId() {
        Object value = variant != null ? variant : motive;
        if (value instanceof de.bluecolored.bluemap.core.util.Key key) return key.getFormatted();
        if (value instanceof String string) return string;
        if (value instanceof java.util.Map<?, ?> map) {
            Object asset = map.get("asset_id");
            if (asset instanceof String string) return string;
        }
        return "minecraft:kebab";
    }
}
