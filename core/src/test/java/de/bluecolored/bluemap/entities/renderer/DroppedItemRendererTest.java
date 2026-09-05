/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.renderer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DroppedItemRendererTest {
    @Test
    void usesVanillaStackCopyThresholds() {
        assertEquals(1, DroppedItemRenderer.copiesForCount(1));
        assertEquals(2, DroppedItemRenderer.copiesForCount(16));
        assertEquals(3, DroppedItemRenderer.copiesForCount(32));
        assertEquals(4, DroppedItemRenderer.copiesForCount(48));
        assertEquals(5, DroppedItemRenderer.copiesForCount(64));
    }
}
