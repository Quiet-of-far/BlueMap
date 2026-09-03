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
import de.bluecolored.bluemap.core.resources.pack.resourcepack.font.MinecraftFont;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.Texture;
import de.bluecolored.bluemap.core.util.Key;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

public final class SpecialEntityRenderUtil {

    private static final MinecraftFont FALLBACK_FONT = MinecraftFont.missingOnly();

    private SpecialEntityRenderUtil() {}

    public static int registerTexture(TextureGallery gallery, String kind, BufferedImage image) throws IOException {
        Key key = registerTextureKey(gallery, kind, image);
        return gallery.get(key);
    }

    /** Registers a generated texture and returns its stable content-derived key. */
    public static Key registerTextureKey(TextureGallery gallery, String kind, BufferedImage image) throws IOException {
        Key key = Key.bluemap("generated/" + kind + "/" + imageHash(image));
        gallery.put(key, Texture.from(key, image));
        return key;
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
            // Looking at the back of a sign, world +X is screen-left. Keep the
            // text's U axis screen-left to screen-right while reversing only
            // the triangle winding. Reversing positions and UVs together would
            // mirror every line on the back face.
            setTriangle(model, first, material, maxX,minY,z,minX,minY,z,minX,maxY,z, 0,1,1,1,1,0,skyLight,blockLight);
            setTriangle(model, first + 1, material, maxX,minY,z,minX,maxY,z,maxX,maxY,z, 0,1,1,0,0,0,skyLight,blockLight);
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
                // Modern sign NBT stores each line as a serialized chat
                // component. A plain JSON string is therefore written as
                // \"text\" (and an empty line as \"\"). Parse every valid JSON
                // value, while retaining non-JSON legacy text verbatim.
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
        return renderText(FALLBACK_FONT, text, maxWidth, foreground, background, shadow, alignment).image();
    }

    public static MinecraftFont.Raster renderText(MinecraftFont font, String text, int maxWidth,
                                                   int foreground, int background, boolean shadow,
                                                   int alignment) {
        return font.renderText(text, maxWidth, foreground, background, shadow, alignment);
    }

    public static BufferedImage renderSignText(List<?> components, int foreground, int background, boolean glowing, int alignment) {
        return renderSignText(FALLBACK_FONT, components, foreground, background, glowing, alignment);
    }

    public static BufferedImage renderSignText(MinecraftFont font, List<?> components, int foreground,
                                               int background, boolean glowing, int alignment) {
        List<String> lines = components.stream()
                .limit(4)
                .map(SpecialEntityRenderUtil::plainText)
                .toList();
        return font.renderSign(lines, foreground, background, glowing, alignment);
    }
}
