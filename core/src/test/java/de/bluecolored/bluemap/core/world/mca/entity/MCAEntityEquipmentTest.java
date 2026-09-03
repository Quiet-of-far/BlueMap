/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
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
