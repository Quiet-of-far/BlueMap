/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires.entity.special;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.List;

import de.bluecolored.bluemap.core.resources.pack.resourcepack.font.MinecraftFont;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpecialEntityRenderUtilTest {

    @Test
    void decodesSerializedAndLegacySignComponents() {
        assertEquals("text", SpecialEntityRenderUtil.plainText("\"text\""));
        assertEquals("", SpecialEntityRenderUtil.plainText("\"\""));
        assertEquals("hello!", SpecialEntityRenderUtil.plainText(
                "{\"text\":\"hello\",\"extra\":[{\"text\":\"!\"}]}"));
        assertEquals("legacy text", SpecialEntityRenderUtil.plainText("legacy text"));
    }

    @Test
    void rendersSignsOnAStableFourLineCanvas() {
        BufferedImage image = SpecialEntityRenderUtil.renderSignText(
                List.of("BlueMap", "sign", "text", "test"),
                0xff000000, 0x00000000, false, 0
        );

        assertEquals(96 * MinecraftFont.RASTER_SCALE, image.getWidth());
        assertEquals(48 * MinecraftFont.RASTER_SCALE, image.getHeight());

        boolean hasText = false;
        for (int y = 0; y < image.getHeight() && !hasText; y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) {
                    hasText = true;
                    break;
                }
            }
        }
        assertTrue(hasText);
    }
}
