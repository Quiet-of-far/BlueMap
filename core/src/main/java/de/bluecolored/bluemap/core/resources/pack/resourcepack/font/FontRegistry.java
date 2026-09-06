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
package de.bluecolored.bluemap.core.resources.pack.resourcepack.font;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.bluecolored.bluemap.core.logger.Logger;
import de.bluecolored.bluemap.core.resources.pack.Pack;
import de.bluecolored.bluemap.core.util.Key;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Loads and bakes the bitmap font providers used by Minecraft 1.21.x. */
public final class FontRegistry {
    private final Map<Key, JsonObject> definitions = new HashMap<>();
    private final Map<Key, byte[]> resources = new HashMap<>();
    private final Map<Key, MinecraftFont> baked = new HashMap<>();

    public synchronized void loadRoot(Path root) throws IOException {
        for (Path namespaceRoot : Pack.list(root.resolve("assets")).toList()) {
            if (!Files.isDirectory(namespaceRoot)) continue;
            String namespace = namespaceRoot.getFileName().toString();
            Path fontRoot = namespaceRoot.resolve("font");
            for (Path file : Pack.walk(fontRoot).filter(Files::isRegularFile).toList()) {
                String relative = normalize(fontRoot.relativize(file));
                if (relative.endsWith(".json")) {
                    Key key = new Key(namespace, relative.substring(0, relative.length() - 5));
                    if (!definitions.containsKey(key)) {
                        try (var reader = Files.newBufferedReader(file)) {
                            definitions.put(key, JsonParser.parseReader(reader).getAsJsonObject());
                        }
                    }
                } else {
                    resources.putIfAbsent(new Key(namespace, "font/" + relative), Files.readAllBytes(file));
                }
            }

            Path textureFontRoot = namespaceRoot.resolve("textures").resolve("font");
            for (Path file : Pack.walk(textureFontRoot).filter(Files::isRegularFile).toList()) {
                String relative = normalize(textureFontRoot.relativize(file));
                resources.putIfAbsent(new Key(namespace, "font/" + relative), Files.readAllBytes(file));
            }
        }
        baked.clear();
    }

    public synchronized MinecraftFont get(Key key) {
        return baked.computeIfAbsent(key, this::bake);
    }

    public MinecraftFont getDefault() {
        return get(Key.minecraft("default"));
    }

    private MinecraftFont bake(Key key) {
        MinecraftFont.Builder builder = new MinecraftFont.Builder();
        try {
            appendProviders(key, builder, new ArrayDeque<>());
        } catch (Exception exception) {
            Logger.global.noFloodWarning("font-bake-" + key.getFormatted(),
                    "Failed to bake Minecraft font " + key + ": " + exception.getMessage());
        }
        return builder.build();
    }

    private void appendProviders(Key key, MinecraftFont.Builder builder, ArrayDeque<Key> stack) throws IOException {
        if (stack.contains(key)) {
            Logger.global.noFloodWarning("font-reference-loop-" + key.getFormatted(),
                    "Ignoring recursive Minecraft font reference: " + key);
            return;
        }
        JsonObject definition = definitions.get(key);
        if (definition == null || !definition.has("providers")) return;
        stack.push(key);
        try {
            for (JsonElement element : definition.getAsJsonArray("providers")) {
                if (!element.isJsonObject()) continue;
                JsonObject provider = element.getAsJsonObject();
                if (!enabled(provider)) continue;
                String type = string(provider, "type", "");
                switch (type) {
                    case "reference" -> appendProviders(Key.parse(string(provider, "id", "minecraft:default")),
                            builder, stack);
                    case "space" -> appendSpaces(provider, builder);
                    case "bitmap" -> appendBitmap(provider, builder);
                    case "unihex" -> appendUnihex(provider, builder);
                    default -> Logger.global.noFloodWarning("unknown-font-provider-" + type,
                            "Unsupported Minecraft font provider: " + type);
                }
            }
        } finally {
            stack.pop();
        }
    }

    private static boolean enabled(JsonObject provider) {
        if (!provider.has("filter") || !provider.get("filter").isJsonObject()) return true;
        JsonObject filter = provider.getAsJsonObject("filter");
        // BlueMap renders the normal, non-uniform, non-Japanese font set.
        if (filter.has("uniform") && filter.get("uniform").getAsBoolean()) return false;
        return !filter.has("jp") || !filter.get("jp").getAsBoolean();
    }

    private static void appendSpaces(JsonObject provider, MinecraftFont.Builder builder) {
        if (!provider.has("advances")) return;
        for (var entry : provider.getAsJsonObject("advances").entrySet()) {
            int advance = Math.round(entry.getValue().getAsFloat());
            entry.getKey().codePoints().forEach(codePoint ->
                    builder.putIfAbsent(codePoint, MinecraftFont.space(advance)));
        }
    }

    private void appendBitmap(JsonObject provider, MinecraftFont.Builder builder) throws IOException {
        byte[] bytes = resources.get(Key.parse(string(provider, "file", "")));
        if (bytes == null) return;
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        if (image == null || !provider.has("chars")) return;
        var rows = provider.getAsJsonArray("chars");
        int rowCount = rows.size();
        int columnCount = 0;
        for (JsonElement row : rows) columnCount = Math.max(columnCount,
                row.getAsString().codePointCount(0, row.getAsString().length()));
        if (rowCount == 0 || columnCount == 0) return;
        int cellWidth = image.getWidth() / columnCount;
        int cellHeight = image.getHeight() / rowCount;
        int logicalHeight = integer(provider, "height", 8);
        int ascent = integer(provider, "ascent", 7);
        int rasterHeight = logicalHeight * MinecraftFont.RASTER_SCALE;
        int rasterWidth = Math.max(1, Math.round(cellWidth * rasterHeight / (float) cellHeight));

        for (int rowIndex = 0; rowIndex < rowCount; rowIndex++) {
            int[] codePoints = rows.get(rowIndex).getAsString().codePoints().toArray();
            for (int column = 0; column < codePoints.length; column++) {
                int right = -1;
                for (int y = 0; y < cellHeight; y++) {
                    for (int x = 0; x < cellWidth; x++) {
                        if ((image.getRGB(column * cellWidth + x, rowIndex * cellHeight + y) >>> 24) != 0)
                            right = Math.max(right, x);
                    }
                }
                int advance = right < 0 ? Math.max(1, logicalHeight / 2) :
                        (int) Math.ceil((right + 1) * logicalHeight / (double) cellHeight) + 1;
                byte[] alpha = new byte[rasterWidth * rasterHeight];
                for (int y = 0; y < rasterHeight; y++) {
                    int sourceY = Math.min(cellHeight - 1, y * cellHeight / rasterHeight);
                    for (int x = 0; x < rasterWidth; x++) {
                        int sourceX = Math.min(cellWidth - 1, x * cellWidth / rasterWidth);
                        alpha[y * rasterWidth + x] = (byte) (image.getRGB(
                                column * cellWidth + sourceX,
                                rowIndex * cellHeight + sourceY) >>> 24);
                    }
                }
                builder.putIfAbsent(codePoints[column], MinecraftFont.glyph(alpha, rasterWidth,
                        rasterHeight, advance, ascent));
            }
        }
    }

    private void appendUnihex(JsonObject provider, MinecraftFont.Builder builder) throws IOException {
        byte[] bytes = resources.get(Key.parse(string(provider, "hex_file", "")));
        if (bytes == null) return;
        Map<Integer, int[]> overrides = new HashMap<>();
        if (provider.has("size_overrides")) {
            for (JsonElement element : provider.getAsJsonArray("size_overrides")) {
                JsonObject override = element.getAsJsonObject();
                int from = firstCodePoint(string(override, "from", ""));
                int to = firstCodePoint(string(override, "to", ""));
                int left = integer(override, "left", 0);
                int right = integer(override, "right", 15);
                for (int codePoint = from; codePoint <= to; codePoint++)
                    overrides.put(codePoint, new int[]{left, right});
            }
        }

        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory() || !entry.getName().endsWith(".hex")) continue;
                String content = new String(zip.readAllBytes(), StandardCharsets.US_ASCII);
                for (String line : content.split("\\R")) appendUnihexLine(line, overrides, builder);
            }
        }
    }

    private static void appendUnihexLine(String line, Map<Integer, int[]> overrides,
                                         MinecraftFont.Builder builder) {
        int separator = line.indexOf(':');
        if (separator <= 0) return;
        try {
            int codePoint = Integer.parseInt(line.substring(0, separator), 16);
            String data = line.substring(separator + 1).trim();
            if (data.isEmpty() || data.length() % 16 != 0) return;
            int sourceWidth = data.length() / 16 * 4;
            int[] bounds = overrides.get(codePoint);
            int left = bounds == null ? sourceWidth : bounds[0];
            int right = bounds == null ? -1 : bounds[1];
            byte[] full = new byte[sourceWidth * 16];
            for (int y = 0; y < 16; y++) {
                String row = data.substring(y * sourceWidth / 4, (y + 1) * sourceWidth / 4);
                for (int x = 0; x < sourceWidth; x++) {
                    int nibble = Character.digit(row.charAt(x / 4), 16);
                    if ((nibble & 1 << (3 - x % 4)) != 0) {
                        full[y * sourceWidth + x] = (byte) 0xff;
                        if (bounds == null) {
                            left = Math.min(left, x);
                            right = Math.max(right, x);
                        }
                    }
                }
            }
            if (right < left) {
                builder.putIfAbsent(codePoint, MinecraftFont.space(4));
                return;
            }
            int width = right - left + 1;
            byte[] cropped = new byte[width * 16];
            for (int y = 0; y < 16; y++)
                System.arraycopy(full, y * sourceWidth + left, cropped, y * width, width);
            int advance = (int) Math.ceil(width / 2d) + 1;
            builder.putIfAbsent(codePoint, MinecraftFont.glyph(cropped, width, 16, advance, 7));
        } catch (RuntimeException ignored) {}
    }

    private static int firstCodePoint(String value) {
        return value.isEmpty() ? 0 : value.codePointAt(0);
    }

    private static String string(JsonObject object, String key, String fallback) {
        return object.has(key) ? object.get(key).getAsString() : fallback;
    }

    private static int integer(JsonObject object, String key, int fallback) {
        return object.has(key) ? object.get(key).getAsInt() : fallback;
    }

    private static String normalize(Path path) {
        return path.toString().replace(path.getFileSystem().getSeparator(), "/");
    }
}
