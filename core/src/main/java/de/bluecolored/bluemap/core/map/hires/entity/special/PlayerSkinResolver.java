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
package de.bluecolored.bluemap.core.map.hires.entity.special;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.bluecolored.bluemap.core.logger.Logger;
import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.world.mca.blockentity.SkullBlockEntity;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/** Resolves signed player-profile texture payloads to static texture-gallery materials. */
public final class PlayerSkinResolver {
    private static final int MAX_SKIN_BYTES = 1024 * 1024;
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private static final Map<String, CompletableFuture<BufferedImage>> CACHE = new ConcurrentHashMap<>();

    private final TextureGallery textureGallery;

    public PlayerSkinResolver(TextureGallery textureGallery) {
        this.textureGallery = textureGallery;
    }

    public int material(SkullBlockEntity.Profile profile) {
        if (profile == null) return -1;
        for (SkullBlockEntity.Property property : profile.getProperties()) {
            if ("textures".equals(property.getName())) return material(property.getValue());
        }
        return -1;
    }

    public int material(Object profileData) {
        if (profileData instanceof SkullBlockEntity.Profile profile) return material(profile);
        if (!(profileData instanceof Map<?, ?> profile)) return -1;
        Object properties = profile.get("properties");
        if (properties instanceof List<?> list) {
            for (Object entry : list) if (entry instanceof Map<?, ?> property &&
                    "textures".equals(String.valueOf(property.get("name"))))
                return material(String.valueOf(property.get("value")));
        }
        return -1;
    }

    private int material(String encodedTextures) {
        String url = textureUrl(encodedTextures);
        if (url == null) return -1;
        try {
            BufferedImage skin = CACHE.computeIfAbsent(url,
                    key -> CompletableFuture.supplyAsync(() -> download(key))).join();
            if (skin == null) return -1;
            return SpecialEntityRenderUtil.registerTexture(textureGallery, "player-skin", skin);
        } catch (Exception exception) {
            Logger.global.noFloodWarning("player-skin-" + Integer.toHexString(url.hashCode()),
                    "Failed to load player-head skin; using the default skin: " + exception.getMessage());
            return -1;
        }
    }

    static String textureUrl(String encodedTextures) {
        try {
            String json = new String(Base64.getDecoder().decode(encodedTextures), java.nio.charset.StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            String url = root.getAsJsonObject("textures").getAsJsonObject("SKIN").get("url").getAsString();
            URI uri = URI.create(url);
            if (!"textures.minecraft.net".equalsIgnoreCase(uri.getHost())) return null;
            return new URI("https", uri.getUserInfo(), uri.getHost(), uri.getPort(),
                    uri.getPath(), uri.getQuery(), null).toString();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static BufferedImage download(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20)).GET().build();
            HttpResponse<byte[]> response = HTTP.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() / 100 != 2 || response.body().length > MAX_SKIN_BYTES)
                throw new IllegalArgumentException("invalid skin response");
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(response.body()));
            return normalize(image);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    static BufferedImage normalize(BufferedImage image) {
        if (image == null || image.getWidth() != 64 || (image.getHeight() != 32 && image.getHeight() != 64))
            throw new IllegalArgumentException("player skin must be 64x32 or 64x64");
        if (image.getHeight() == 64) return image;
        BufferedImage expanded = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = expanded.createGraphics();
        graphics.drawImage(image, 0, 0, null);
        graphics.dispose();
        return expanded;
    }
}
