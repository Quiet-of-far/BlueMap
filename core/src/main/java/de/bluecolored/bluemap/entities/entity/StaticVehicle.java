/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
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
