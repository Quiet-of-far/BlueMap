/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.entity;

import de.bluecolored.bluemap.core.world.mca.entity.MCAEntity;
import de.bluecolored.bluenbt.NBTName;
import lombok.Getter;

import java.util.Locale;

/** Tolerant persistent state shared by boats, minecarts and end crystals. */
@Getter
@SuppressWarnings("FieldMayBeFinal")
public class StaticVehicle extends MCAEntity {
    @NBTName("Type") Object legacyType;
    Object variant;
    @NBTName("ShowBottom") Boolean showBottom;
    @NBTName("BeamTarget") Object beamTarget;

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
}
