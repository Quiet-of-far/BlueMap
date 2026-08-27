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

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.TileModel;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.Texture;
import de.bluecolored.bluemap.core.util.Key;

import java.awt.*;
import java.awt.font.TextAttribute;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class SpecialEntityRenderUtil {

    private SpecialEntityRenderUtil() {}

    public static int registerTexture(TextureGallery gallery, String kind, BufferedImage image) throws IOException {
        Key key = Key.bluemap("generated/" + kind + "/" + imageHash(image));
        gallery.put(key, Texture.from(key, image));
        return gallery.get(key);
    }

    private static String imageHash(BufferedImage image) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            ByteBuffer header = ByteBuffer.allocate(8).putInt(image.getWidth()).putInt(image.getHeight());
            digest.update(header.array());
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int argb = image.getRGB(x, y);
                    digest.update((byte) (argb >>> 24));
                    digest.update((byte) (argb >>> 16));
                    digest.update((byte) (argb >>> 8));
                    digest.update((byte) argb);
                }
            }
            return java.util.HexFormat.of().formatHex(digest.digest(), 0, 16);
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    public static void addDoubleSidedQuad(
            TileModelView view, int material,
            float minX, float minY, float maxX, float maxY, float z,
            int skyLight, int blockLight
    ) {
        TileModel model = view.getTileModel();
        int first = view.add(4);
        setTriangle(model, first, material,
                minX, minY, z, maxX, minY, z, maxX, maxY, z,
                0, 1, 1, 1, 1, 0, skyLight, blockLight);
        setTriangle(model, first + 1, material,
                minX, minY, z, maxX, maxY, z, minX, maxY, z,
                0, 1, 1, 0, 0, 0, skyLight, blockLight);
        setTriangle(model, first + 2, material,
                maxX, minY, z, minX, minY, z, minX, maxY, z,
                1, 1, 0, 1, 0, 0, skyLight, blockLight);
        setTriangle(model, first + 3, material,
                maxX, minY, z, minX, maxY, z, maxX, maxY, z,
                1, 1, 0, 0, 1, 0, skyLight, blockLight);
    }

    public static void addDoubleSidedQuadMirroredU(
            TileModelView view, int material,
            float minX, float minY, float maxX, float maxY, float z,
            int skyLight, int blockLight
    ) {
        TileModel model = view.getTileModel();
        int first = view.add(4);
        setTriangle(model, first, material,
                minX, minY, z, maxX, minY, z, maxX, maxY, z,
                1, 1, 0, 1, 0, 0, skyLight, blockLight);
        setTriangle(model, first + 1, material,
                minX, minY, z, maxX, maxY, z, minX, maxY, z,
                1, 1, 0, 0, 1, 0, skyLight, blockLight);
        setTriangle(model, first + 2, material,
                maxX, minY, z, minX, minY, z, minX, maxY, z,
                0, 1, 1, 1, 1, 0, skyLight, blockLight);
        setTriangle(model, first + 3, material,
                maxX, minY, z, minX, maxY, z, maxX, maxY, z,
                0, 1, 1, 0, 0, 0, skyLight, blockLight);
    }

    public static void addQuad(
            TileModelView view, int material,
            float minX, float minY, float maxX, float maxY, float z,
            int skyLight, int blockLight, boolean reverse
    ) {
        TileModel model = view.getTileModel();
        int first = view.add(2);
        if (!reverse) {
            setTriangle(model, first, material, minX,minY,z,maxX,minY,z,maxX,maxY,z, 0,1,1,1,1,0,skyLight,blockLight);
            setTriangle(model, first + 1, material, minX,minY,z,maxX,maxY,z,minX,maxY,z, 0,1,1,0,0,0,skyLight,blockLight);
        } else {
            setTriangle(model, first, material, maxX,minY,z,minX,minY,z,minX,maxY,z, 1,1,0,1,0,0,skyLight,blockLight);
            setTriangle(model, first + 1, material, maxX,minY,z,minX,maxY,z,maxX,maxY,z, 1,1,0,0,1,0,skyLight,blockLight);
        }
    }

    public static void addBox(
            TileModelView view, int material,
            float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
            int skyLight, int blockLight
    ) {
        addFace(view, material, minX,minY,minZ, maxX,minY,minZ, maxX,maxY,minZ, minX,maxY,minZ, skyLight,blockLight);
        addFace(view, material, maxX,minY,maxZ, minX,minY,maxZ, minX,maxY,maxZ, maxX,maxY,maxZ, skyLight,blockLight);
        addFace(view, material, minX,minY,maxZ, minX,minY,minZ, minX,maxY,minZ, minX,maxY,maxZ, skyLight,blockLight);
        addFace(view, material, maxX,minY,minZ, maxX,minY,maxZ, maxX,maxY,maxZ, maxX,maxY,minZ, skyLight,blockLight);
        addFace(view, material, minX,maxY,minZ, maxX,maxY,minZ, maxX,maxY,maxZ, minX,maxY,maxZ, skyLight,blockLight);
        addFace(view, material, minX,minY,maxZ, maxX,minY,maxZ, maxX,minY,minZ, minX,minY,minZ, skyLight,blockLight);
    }

    private static void addFace(TileModelView view, int material,
                                float x0,float y0,float z0,float x1,float y1,float z1,
                                float x2,float y2,float z2,float x3,float y3,float z3,
                                int skyLight,int blockLight) {
        TileModel model = view.getTileModel();
        int first = view.add(2);
        // addBox supplies its corners in inward order. Reverse each triangle so
        // browser FrontSide culling keeps the outside of the box visible.
        setTriangle(model, first, material, x0,y0,z0,x2,y2,z2,x1,y1,z1, 0,1,1,0,1,1,skyLight,blockLight);
        setTriangle(model, first + 1, material, x0,y0,z0,x3,y3,z3,x2,y2,z2, 0,1,0,0,1,0,skyLight,blockLight);
    }

    private static void setTriangle(TileModel model, int face, int material,
                                    float x0,float y0,float z0,float x1,float y1,float z1,float x2,float y2,float z2,
                                    float u0,float v0,float u1,float v1,float u2,float v2,
                                    int skyLight,int blockLight) {
        model.setPositions(face, x0,y0,z0,x1,y1,z1,x2,y2,z2);
        model.setUvs(face, u0,v0,u1,v1,u2,v2);
        model.setAOs(face, 1f,1f,1f);
        model.setColor(face, 1f,1f,1f);
        model.setSunlight(face, skyLight);
        model.setBlocklight(face, blockLight);
        model.setMaterialIndex(face, material);
    }

    public static String plainText(Object component) {
        if (component == null) return "";
        if (component instanceof String string) {
            try {
                if (string.startsWith("{") || string.startsWith("["))
                    return plainText(JsonParser.parseString(string));
            } catch (RuntimeException ignored) {}
            return string;
        }
        if (component instanceof JsonElement json) return plainText(json);
        if (component instanceof java.util.Map<?, ?> map) {
            StringBuilder result = new StringBuilder();
            Object text = map.get("text");
            if (text != null) result.append(text);
            Object translate = map.get("translate");
            if (result.isEmpty() && translate != null) result.append(translate);
            Object extra = map.get("extra");
            if (extra instanceof Iterable<?> iterable)
                iterable.forEach(value -> result.append(plainText(value)));
            return result.toString();
        }
        if (component instanceof Iterable<?> iterable) {
            StringBuilder result = new StringBuilder();
            iterable.forEach(value -> result.append(plainText(value)));
            return result.toString();
        }
        return String.valueOf(component);
    }

    private static String plainText(JsonElement element) {
        if (element.isJsonPrimitive()) return element.getAsString();
        if (element.isJsonArray()) {
            StringBuilder result = new StringBuilder();
            element.getAsJsonArray().forEach(value -> result.append(plainText(value)));
            return result.toString();
        }
        if (!element.isJsonObject()) return "";
        StringBuilder result = new StringBuilder();
        if (element.getAsJsonObject().has("text")) result.append(element.getAsJsonObject().get("text").getAsString());
        else if (element.getAsJsonObject().has("translate")) result.append(element.getAsJsonObject().get("translate").getAsString());
        if (element.getAsJsonObject().has("extra")) result.append(plainText(element.getAsJsonObject().get("extra")));
        return result.toString();
    }

    public static BufferedImage renderText(List<?> components, int maxWidth, int foreground, int background, boolean shadow, int alignment) {
        String text = components.stream().map(SpecialEntityRenderUtil::plainText)
                .collect(java.util.stream.Collectors.joining("\n"));
        return renderText(text, maxWidth, foreground, background, shadow, alignment);
    }

    public static BufferedImage renderText(String text, int maxWidth, int foreground, int background, boolean shadow, int alignment) {
        // Vanilla uses a 9 px font and advances text-display lines by 10 px.
        Font font = displayableFont(text, 9);
        BufferedImage measureImage = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D measureGraphics = measureImage.createGraphics();
        FontMetrics metrics = measureGraphics.getFontMetrics(font);
        int widthLimit = Math.max(16, maxWidth);
        List<String> lines = wrap(text, metrics, widthLimit);
        int width = Math.max(1, Math.min(widthLimit, lines.stream().mapToInt(metrics::stringWidth).max().orElse(1)) + 2);
        int height = Math.max(1, lines.size() * 10);
        measureGraphics.dispose();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setComposite(AlphaComposite.Src);
        graphics.setColor(new java.awt.Color(background, true));
        graphics.fillRect(0, 0, width, height);
        graphics.setFont(font);
        for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
            String line = lines.get(lineIndex);
            int lineWidth = metrics.stringWidth(line);
            int x = alignment < 0 ? 1 : alignment > 0 ? width - lineWidth - 1 : (width - lineWidth) / 2;
            int y = lineIndex * 10 + Math.max(0, (10 - metrics.getHeight()) / 2) + metrics.getAscent();
            if (shadow) {
                graphics.setColor(new java.awt.Color(0xA0000000, true));
                graphics.drawString(line, x + 1, y + 1);
            }
            graphics.setColor(new java.awt.Color(foreground, true));
            graphics.drawString(line, x, y);
        }
        graphics.dispose();
        return image;
    }

    public static BufferedImage renderSignText(List<?> components, int foreground, int background, boolean glowing, int alignment) {
        List<String> lines = components.stream()
                .limit(4)
                .map(SpecialEntityRenderUtil::plainText)
                .toList();
        String allText = String.join("", lines);
        Font font = displayableFont(allText, 10).deriveFont(Map.of(TextAttribute.KERNING, TextAttribute.KERNING_ON));
        int width = 96, height = 48, lineHeight = 10;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setComposite(AlphaComposite.Src);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        graphics.setColor(new java.awt.Color(background, true));
        graphics.fillRect(0, 0, width, height);
        graphics.setFont(font);
        FontMetrics metrics = graphics.getFontMetrics();
        int top = (height - lineHeight * 4) / 2;
        for (int i = 0; i < 4; i++) {
            String line = i < lines.size() ? lines.get(i) : "";
            int lineWidth = metrics.stringWidth(line);
            int x = alignment < 0 ? 3 : alignment > 0 ? width - lineWidth - 3 : (width - lineWidth) / 2;
            int y = top + i * lineHeight + metrics.getAscent();
            if (glowing && !line.isEmpty()) {
                graphics.setColor(new java.awt.Color(0xA0000000, true));
                graphics.drawString(line, x - 1, y);
                graphics.drawString(line, x + 1, y);
                graphics.drawString(line, x, y - 1);
                graphics.drawString(line, x, y + 1);
            }
            graphics.setColor(new java.awt.Color(foreground, true));
            graphics.drawString(line, x, y);
        }
        graphics.dispose();
        return image;
    }

    private static Font displayableFont(String text, int size) {
        String[] candidates = {"Noto Sans CJK SC", "Microsoft YaHei", "PingFang SC", Font.SANS_SERIF};
        for (String candidate : candidates) {
            Font font = new Font(candidate, Font.PLAIN, size);
            if (font.canDisplayUpTo(text) < 0) return font;
        }
        return new Font(Font.SANS_SERIF, Font.PLAIN, size);
    }

    private static List<String> wrap(String text, FontMetrics metrics, int maxWidth) {
        List<String> result = new ArrayList<>();
        for (String sourceLine : text.split("\\R", -1)) {
            if (sourceLine.isEmpty()) { result.add(""); continue; }
            StringBuilder line = new StringBuilder();
            for (int offset = 0; offset < sourceLine.length();) {
                int codePoint = sourceLine.codePointAt(offset);
                String candidate = line.toString() + new String(Character.toChars(codePoint));
                if (!line.isEmpty() && metrics.stringWidth(candidate) > maxWidth) {
                    result.add(line.toString());
                    line.setLength(0);
                }
                line.appendCodePoint(codePoint);
                offset += Character.charCount(codePoint);
            }
            result.add(line.toString());
        }
        return result.isEmpty() ? List.of("") : result;
    }
}
