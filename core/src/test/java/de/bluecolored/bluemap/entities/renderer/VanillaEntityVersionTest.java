/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.renderer;

import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.VillagerHat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VanillaEntityVersionTest {
    @Test
    void selectsVersionFamiliesAcrossSupportedRange() {
        assertEquals(VanillaEntityVersion.Family.LEGACY, VanillaEntityVersion.family("1.19.4"));
        assertEquals(VanillaEntityVersion.Family.LEGACY, VanillaEntityVersion.family("1.20.4"));
        assertEquals(VanillaEntityVersion.Family.COMPONENTS, VanillaEntityVersion.family("1.20.5"));
        assertEquals(VanillaEntityVersion.Family.COMPONENTS, VanillaEntityVersion.family("1.21.1"));
        assertEquals(VanillaEntityVersion.Family.VARIANT_REGISTRIES, VanillaEntityVersion.family("1.21.5"));
        assertEquals(VanillaEntityVersion.Family.MODERN, VanillaEntityVersion.family("26.1"));
    }

    @Test
    void followsVanillaVillagerHatVisibilityRule() {
        assertTrue(VillagerRenderer.shouldRenderTypeHat(VillagerHat.FULL, VillagerHat.NONE));
        assertTrue(VillagerRenderer.shouldRenderTypeHat(VillagerHat.PARTIAL, VillagerHat.PARTIAL));
        assertFalse(VillagerRenderer.shouldRenderTypeHat(VillagerHat.FULL, VillagerHat.PARTIAL));
        assertFalse(VillagerRenderer.shouldRenderTypeHat(VillagerHat.NONE, VillagerHat.FULL));
    }
}
