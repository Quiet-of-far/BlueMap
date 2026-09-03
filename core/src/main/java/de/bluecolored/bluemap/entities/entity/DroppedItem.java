/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.entity;

import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;
import de.bluecolored.bluemap.core.world.mca.entity.MCAEntity;
import de.bluecolored.bluenbt.NBTName;
import lombok.Getter;

/** Item-entity state across the legacy Item and component-era item field. */
@Getter
@SuppressWarnings("FieldMayBeFinal")
public class DroppedItem extends MCAEntity {
    @NBTName("Item") ItemStackData legacyItem;
    ItemStackData item;

    public ItemStackData stack() {
        return item != null ? item : legacyItem;
    }
}
