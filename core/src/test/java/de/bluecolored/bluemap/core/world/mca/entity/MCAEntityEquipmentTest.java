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

import de.bluecolored.bluemap.core.util.Key;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MCAEntityEquipmentTest {

    @Test
    void readsLegacyHandItemsWithoutDroppingComponents() {
        MCAEntity entity = new MCAEntity();
        entity.handItems = List.of(
                Map.of("id", "minecraft:crossbow", "Count", (byte) 1,
                        "components", Map.of("minecraft:custom_model_data", Map.of("floats", List.of(3f)))),
                Map.of("id", "minecraft:shield", "Count", (byte) 1)
        );

        ItemStackData main = entity.getEquipmentItem("mainhand");
        assertNotNull(main);
        assertEquals(Key.minecraft("crossbow"), main.getId());
        assertTrue(main.getComponents().containsKey("minecraft:custom_model_data"));
        assertEquals(Key.minecraft("shield"), entity.getEquipmentItem("offhand").getId());
    }

    @Test
    void modernNamedEquipmentTakesPriorityAndAirIsEmpty() {
        MCAEntity entity = new MCAEntity();
        entity.handItems = List.of(Map.of("id", "minecraft:bow"));
        entity.equipmentSlots = Map.of(
                "mainhand", Map.of("id", "minecraft:diamond_sword", "count", 1),
                "offhand", Map.of("id", "minecraft:air", "count", 1)
        );

        assertEquals(Key.minecraft("diamond_sword"), entity.getEquipmentItem("mainhand").getId());
        assertNull(entity.getEquipmentItem("offhand"));
    }
}
