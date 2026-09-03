/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.entity;

import de.bluecolored.bluenbt.NBTName;
import lombok.Getter;

/** Persistent armor-stand visibility and size flags. */
@Getter
@SuppressWarnings("FieldMayBeFinal")
public class ArmorStand extends VanillaMob {
    @NBTName("Small") boolean small;
    @NBTName("Invisible") boolean invisible;
    @NBTName("ShowArms") boolean showArms;
    @NBTName("NoBasePlate") boolean noBasePlate;
    @NBTName("Marker") boolean marker;
}
