/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.core.resources.pack.resourcepack;

import de.bluecolored.bluemap.core.resources.pack.PackVersion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ResourcePackVersionContextTest {
    @Test
    void preservesOldConstructorAndExactClientVersion() {
        assertNull(new ResourcePack(new PackVersion(34, 0)).getMinecraftVersionId());
        assertEquals("1.21.1", new ResourcePack(new PackVersion(34, 0), "1.21.1").getMinecraftVersionId());
    }
}
