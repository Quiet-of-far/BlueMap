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

import de.bluecolored.bluemap.core.map.hires.entity.EntityRendererType;
import de.bluecolored.bluemap.core.util.Key;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class EntityRenderingRegistryTest {

    @Test
    void registersBundledAndSpecialEntityTypes() {
        assertEquals(BlockDisplayEntity.class, EntityType.REGISTRY.get(Key.minecraft("block_display")).getEntityClass());
        assertEquals(TextDisplayEntity.class, EntityType.REGISTRY.get(Key.minecraft("text_display")).getEntityClass());
        assertEquals(ItemFrameEntity.class, EntityType.REGISTRY.get(Key.minecraft("glow_item_frame")).getEntityClass());
        assertNotNull(EntityType.REGISTRY.get(Key.minecraft("cat")));
        assertEquals(de.bluecolored.bluemap.entities.entity.Villager.class,
                EntityType.REGISTRY.get(Key.minecraft("villager")).getEntityClass());
        assertNotNull(EntityType.REGISTRY.get(Key.minecraft("wandering_trader")));
        assertNotNull(EntityType.REGISTRY.get(Key.minecraft("zombie_villager")));
        assertNotNull(EntityRendererType.REGISTRY.get(Key.minecraft("villager")));
        assertNotNull(EntityRendererType.REGISTRY.get(Key.minecraft("wandering_trader")));
        assertEquals(de.bluecolored.bluemap.entities.entity.VanillaMob.class,
                EntityType.REGISTRY.get(Key.minecraft("creeper")).getEntityClass());
        assertEquals(de.bluecolored.bluemap.entities.entity.VanillaMob.class,
                EntityType.REGISTRY.get(Key.minecraft("wolf")).getEntityClass());
        assertEquals(de.bluecolored.bluemap.entities.entity.VanillaMob.class,
                EntityType.REGISTRY.get(Key.minecraft("iron_golem")).getEntityClass());
        assertEquals(de.bluecolored.bluemap.entities.entity.VanillaMob.class,
                EntityType.REGISTRY.get(Key.minecraft("dolphin")).getEntityClass());
        assertNotNull(EntityRendererType.REGISTRY.get(Key.minecraft("vanilla_mob")));
        assertNotNull(EntityRendererType.REGISTRY.get(Key.bluemap("painting")));
        assertEquals(de.bluecolored.bluemap.entities.entity.StaticVehicle.class,
                EntityType.REGISTRY.get(Key.minecraft("tnt_minecart")).getEntityClass());
        assertEquals(de.bluecolored.bluemap.entities.entity.StaticVehicle.class,
                EntityType.REGISTRY.get(Key.minecraft("bamboo_chest_raft")).getEntityClass());
        assertEquals(de.bluecolored.bluemap.entities.entity.DroppedItem.class,
                EntityType.REGISTRY.get(Key.minecraft("item")).getEntityClass());
        assertEquals(de.bluecolored.bluemap.entities.entity.DroppedItem.class,
                EntityType.REGISTRY.get(Key.minecraft("wither_skull")).getEntityClass());
        assertEquals(de.bluecolored.bluemap.entities.entity.DroppedItem.class,
                EntityType.REGISTRY.get(Key.minecraft("firework_rocket")).getEntityClass());
        assertNotNull(EntityRendererType.REGISTRY.get(Key.minecraft("static_vehicle")));
        assertNotNull(EntityRendererType.REGISTRY.get(Key.minecraft("dropped_item")));
    }
}
