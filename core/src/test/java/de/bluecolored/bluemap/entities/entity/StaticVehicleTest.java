/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.entity;

import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.BlockState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StaticVehicleTest {
    @Test
    void normalizesModernDisplayAndPoweredState() {
        StaticVehicle vehicle = new StaticVehicle();
        vehicle.modernDisplayState = new BlockState(Key.minecraft("barrel"));
        vehicle.modernDisplayOffset = 9;
        vehicle.fuel = 20;
        vehicle.tntFuse = 7;

        assertEquals(Key.minecraft("barrel"), vehicle.resolvedDisplayState().getId());
        assertEquals(9, vehicle.resolvedDisplayOffset());
        assertTrue(vehicle.hasFuel());
        assertEquals(7, vehicle.resolvedFuse());
    }
}
