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
package de.bluecolored.bluemap.entities.entity;

import de.bluecolored.bluemap.core.world.mca.entity.MCAEntity;
import de.bluecolored.bluenbt.NBTName;
import lombok.Getter;
import de.bluecolored.bluemap.core.world.BlockState;

import java.util.Locale;

/** Tolerant persistent state shared by boats, minecarts and end crystals. */
@Getter
@SuppressWarnings("FieldMayBeFinal")
public class StaticVehicle extends MCAEntity {
    @NBTName("Type") Object legacyType;
    Object variant;
    @NBTName("ShowBottom") Boolean showBottom;
    @NBTName("BeamTarget") Object beamTarget;
    @NBTName("DisplayState") BlockState displayState;
    @NBTName("display_state") BlockState modernDisplayState;
    @NBTName("DisplayOffset") Integer displayOffset;
    @NBTName("display_offset") Integer modernDisplayOffset;
    @NBTName("TNTFuse") int tntFuse = -1;
    @NBTName("Fuse") int fuse = -1;
    @NBTName("Fuel") int fuel;
    @NBTName("PushX") double pushX;
    @NBTName("PushZ") double pushZ;

    public String variantName() {
        Object value = variant != null ? variant : legacyType;
        if (value == null) return "";
        String result = value.toString().toLowerCase(Locale.ROOT);
        int colon = result.indexOf(':');
        return colon < 0 ? result : result.substring(colon + 1);
    }

    public boolean shouldShowBottom() {
        return showBottom == null || showBottom;
    }

    public BlockState resolvedDisplayState() {
        return modernDisplayState != null ? modernDisplayState : displayState;
    }

    public int resolvedDisplayOffset() {
        Integer value = modernDisplayOffset != null ? modernDisplayOffset : displayOffset;
        return value == null ? 6 : value;
    }

    public int resolvedFuse() {
        return tntFuse >= 0 ? tntFuse : fuse;
    }

    public boolean hasFuel() {
        return fuel > 0;
    }
}
