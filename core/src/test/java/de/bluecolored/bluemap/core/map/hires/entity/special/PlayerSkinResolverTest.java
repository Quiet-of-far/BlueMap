/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires.entity.special;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PlayerSkinResolverTest {

    @Test
    void acceptsOnlyTheMinecraftTextureCdnAndUpgradesHttps() {
        assertEquals("https://textures.minecraft.net/texture/abc", PlayerSkinResolver.textureUrl(payload(
                "http://textures.minecraft.net/texture/abc")));
        assertNull(PlayerSkinResolver.textureUrl(payload("https://example.com/skin.png")));
        assertNull(PlayerSkinResolver.textureUrl("not-base64"));
    }

    @Test
    void expandsLegacySkinsWithoutRescalingUvSpace() {
        BufferedImage legacy = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        legacy.setRGB(10, 10, 0xff123456);
        BufferedImage normalized = PlayerSkinResolver.normalize(legacy);
        assertEquals(64, normalized.getWidth());
        assertEquals(64, normalized.getHeight());
        assertEquals(0xff123456, normalized.getRGB(10, 10));
        assertEquals(0, normalized.getRGB(10, 40));
    }

    private static String payload(String url) {
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
