/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.renderer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StaticVehicleRendererTest {
    @Test
    void resolvesLegacyAndModernBoatFamilies() {
        assertEquals("spruce", StaticVehicleRenderer.boatWood("boat", "SPRuce".toLowerCase()));
        assertEquals("dark_oak", StaticVehicleRenderer.boatWood("dark_oak_chest_boat", ""));
        assertEquals("bamboo", StaticVehicleRenderer.boatWood("bamboo_chest_raft", ""));
        assertEquals("oak", StaticVehicleRenderer.boatWood("boat", "unknown_data_pack_type"));
    }
}
