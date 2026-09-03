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

import com.flowpowered.math.vector.Vector2f;
import com.flowpowered.math.vector.Vector3d;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluenbt.NBTName;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.UUID;
import java.util.List;
import java.util.Map;

@Getter
@EqualsAndHashCode
@ToString
@SuppressWarnings("FieldMayBeFinal")
public class MCAEntity implements Entity {

    private static final Entity[] EMPTY_PASSENGERS = new Entity[0];

    Key id;
    @NBTName("UUID") UUID uuid;
    @NBTName("CustomName") Object customName;
    @NBTName("CustomNameVisible") boolean customNameVisible;
    @NBTName("Pos") Vector3d pos;
    @NBTName("Motion") Vector3d motion;
    @NBTName("Rotation") Vector2f rotation;
    @NBTName("Passengers") Entity[] passengers = EMPTY_PASSENGERS;
    /** Legacy (through 1.21.4) living-entity equipment lists. */
    @NBTName("HandItems") List<Object> handItems = List.of();
    @NBTName("ArmorItems") List<Object> armorItems = List.of();
    /** Component-era named equipment slots. Values remain tolerant NBT maps. */
    @NBTName("equipment") Map<String, Object> equipmentSlots = Map.of();
    @NBTName("LeftHanded") boolean leftHanded;

    public ItemStackData getEquipmentItem(String slot) {
        Object value = equipmentSlots == null ? null : equipmentSlots.get(slot);
        if (value == null && equipmentSlots != null) value = equipmentSlots.get("minecraft:" + slot);
        if (value == null && ("mainhand".equals(slot) || "offhand".equals(slot))) {
            int index = "mainhand".equals(slot) ? 0 : 1;
            if (handItems != null && handItems.size() > index) value = handItems.get(index);
        }
        if (value == null) return null;
        ItemStackData item = ItemStackData.from(value);
        return item == null || item.getId() == null || Key.minecraft("air").equals(item.getId()) ? null : item;
    }

}
