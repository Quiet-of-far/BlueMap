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

import de.bluecolored.bluemap.core.logger.Logger;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A baked Minecraft bitmap font using vanilla's logical 9 px metrics. */
public final class MinecraftFont {
    public static final int RASTER_SCALE = 2;
    private static final int BASELINE = 7;
    private static final Glyph MISSING = missingGlyph();

    private final Map<Integer, Glyph> glyphs;
    private final boolean warnMissingGlyphs;

    MinecraftFont(Map<Integer, Glyph> glyphs, boolean warnMissingGlyphs) {
        this.glyphs = Map.copyOf(glyphs);
        this.warnMissingGlyphs = warnMissingGlyphs;
    }

    public static MinecraftFont missingOnly() {
        return new MinecraftFont(Map.of(), false);
    }

    public Raster renderText(String text, int maxWidth, int foreground, int background,
                             boolean shadow, int alignment) {
        int widthLimit = Math.max(16, maxWidth);
        List<String> lines = wrap(text, widthLimit);
        int logicalWidth = Math.max(1, Math.min(widthLimit,
                lines.stream().mapToInt(this::width).max().orElse(1)) + 2);
        int logicalHeight = Math.max(1, lines.size() * 10);
        BufferedImage image = image(logicalWidth, logicalHeight, background);

        for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
            String line = lines.get(lineIndex);
            int lineWidth = width(line);
            int x = alignment < 0 ? 1 : alignment > 0 ? logicalWidth - lineWidth - 1 :
                    (logicalWidth - lineWidth) / 2;
            int y = lineIndex * 10;
            if (shadow) drawString(image, line, x + 1, y + 1, 0xa0000000);
            drawString(image, line, x, y, foreground);
        }

        return new Raster(image, logicalWidth, logicalHeight);
    }

    public BufferedImage renderSign(List<String> lines, int foreground, int background,
                                    boolean glowing, int alignment) {
        int logicalWidth = 96;
        int logicalHeight = 48;
        BufferedImage image = image(logicalWidth, logicalHeight, background);
        int top = (logicalHeight - 40) / 2;
        for (int i = 0; i < 4; i++) {
            String line = i < lines.size() ? lines.get(i) : "";
            int lineWidth = width(line);
            int x = alignment < 0 ? 3 : alignment > 0 ? logicalWidth - lineWidth - 3 :
                    (logicalWidth - lineWidth) / 2;
            int y = top + i * 10;
            if (glowing && !line.isEmpty()) {
                drawString(image, line, x - 1, y, 0xa0000000);
                drawString(image, line, x + 1, y, 0xa0000000);
                drawString(image, line, x, y - 1, 0xa0000000);
                drawString(image, line, x, y + 1, 0xa0000000);
            }
            drawString(image, line, x, y, foreground);
        }
        return image;
    }

    public int width(String text) {
        int width = 0;
        for (int offset = 0; offset < text.length();) {
            int codePoint = text.codePointAt(offset);
            width += glyph(codePoint).advance();
            offset += Character.charCount(codePoint);
        }
        return width;
    }

    private List<String> wrap(String text, int maxWidth) {
        List<String> result = new ArrayList<>();
        for (String sourceLine : text.split("\\R", -1)) {
            if (sourceLine.isEmpty()) {
                result.add("");
                continue;
            }
            StringBuilder line = new StringBuilder();
            int lineWidth = 0;
            for (int offset = 0; offset < sourceLine.length();) {
                int codePoint = sourceLine.codePointAt(offset);
                int advance = glyph(codePoint).advance();
                if (!line.isEmpty() && lineWidth + advance > maxWidth) {
                    result.add(line.toString());
                    line.setLength(0);
                    lineWidth = 0;
                }
                line.appendCodePoint(codePoint);
                lineWidth += advance;
                offset += Character.charCount(codePoint);
            }
            result.add(line.toString());
        }
        return result.isEmpty() ? List.of("") : result;
    }

    private void drawString(BufferedImage target, String text, int x, int lineTop, int color) {
        int cursor = x;
        for (int offset = 0; offset < text.length();) {
            int codePoint = text.codePointAt(offset);
            Glyph glyph = glyph(codePoint);
            glyph.draw(target, cursor * RASTER_SCALE,
                    (lineTop + BASELINE - glyph.ascent()) * RASTER_SCALE, color);
            cursor += glyph.advance();
            offset += Character.charCount(codePoint);
        }
    }

    private Glyph glyph(int codePoint) {
        Glyph glyph = glyphs.get(codePoint);
        if (glyph != null) return glyph;
        if (warnMissingGlyphs) {
            String hex = Integer.toHexString(codePoint).toUpperCase(java.util.Locale.ROOT);
            Logger.global.noFloodWarning("missing-font-glyph-" + hex,
                    "Minecraft default font has no glyph for U+" + hex);
        }
        return MISSING;
    }

    private static BufferedImage image(int logicalWidth, int logicalHeight, int background) {
        BufferedImage image = new BufferedImage(logicalWidth * RASTER_SCALE,
                logicalHeight * RASTER_SCALE, BufferedImage.TYPE_INT_ARGB);
        if (background != 0) {
            for (int y = 0; y < image.getHeight(); y++)
                for (int x = 0; x < image.getWidth(); x++) image.setRGB(x, y, background);
        }
        return image;
    }

    static Glyph glyph(byte[] alpha, int width, int height, int advance, int ascent) {
        return new Glyph(alpha, width, height, advance, ascent);
    }

    static Glyph space(int advance) {
        return new Glyph(new byte[0], 0, 0, advance, BASELINE);
    }

    private static Glyph missingGlyph() {
        int width = 5 * RASTER_SCALE;
        int height = 8 * RASTER_SCALE;
        byte[] alpha = new byte[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (x < RASTER_SCALE || x >= width - RASTER_SCALE ||
                        y < RASTER_SCALE || y >= height - RASTER_SCALE)
                    alpha[y * width + x] = (byte) 0xff;
            }
        }
        return new Glyph(alpha, width, height, 6, BASELINE);
    }

    static final class Glyph {
        private final byte[] alpha;
        private final int width;
        private final int height;
        private final int advance;
        private final int ascent;

        private Glyph(byte[] alpha, int width, int height, int advance, int ascent) {
            this.alpha = alpha;
            this.width = width;
            this.height = height;
            this.advance = Math.max(0, advance);
            this.ascent = ascent;
        }

        int advance() {
            return advance;
        }

        int ascent() {
            return ascent;
        }

        void draw(BufferedImage target, int targetX, int targetY, int color) {
            int colorAlpha = color >>> 24;
            if (colorAlpha == 0) return;
            for (int y = 0; y < height; y++) {
                int py = targetY + y;
                if (py < 0 || py >= target.getHeight()) continue;
                for (int x = 0; x < width; x++) {
                    int px = targetX + x;
                    if (px < 0 || px >= target.getWidth()) continue;
                    int mask = Byte.toUnsignedInt(alpha[y * width + x]);
                    if (mask == 0) continue;
                    blend(target, px, py, color, colorAlpha * mask / 255);
                }
            }
        }

        private static void blend(BufferedImage target, int x, int y, int color, int sourceAlpha) {
            int destination = target.getRGB(x, y);
            int destinationAlpha = destination >>> 24;
            int inverse = 255 - sourceAlpha;
            int outAlpha = sourceAlpha + destinationAlpha * inverse / 255;
            if (outAlpha == 0) {
                target.setRGB(x, y, 0);
                return;
            }
            int sourceR = color >> 16 & 0xff;
            int sourceG = color >> 8 & 0xff;
            int sourceB = color & 0xff;
            int destinationWeight = destinationAlpha * inverse / 255;
            int r = (sourceR * sourceAlpha + (destination >> 16 & 0xff) * destinationWeight) / outAlpha;
            int g = (sourceG * sourceAlpha + (destination >> 8 & 0xff) * destinationWeight) / outAlpha;
            int b = (sourceB * sourceAlpha + (destination & 0xff) * destinationWeight) / outAlpha;
            target.setRGB(x, y, outAlpha << 24 | r << 16 | g << 8 | b);
        }
    }

    public record Raster(BufferedImage image, int logicalWidth, int logicalHeight) {}

    static final class Builder {
        private final Map<Integer, Glyph> glyphs = new HashMap<>();

        void putIfAbsent(int codePoint, Glyph glyph) {
            if (codePoint != 0) glyphs.putIfAbsent(codePoint, glyph);
        }

        MinecraftFont build() {
            return new MinecraftFont(glyphs, true);
        }
    }
}
