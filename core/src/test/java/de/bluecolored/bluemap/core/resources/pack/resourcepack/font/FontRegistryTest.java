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

import de.bluecolored.bluemap.core.util.Key;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FontRegistryTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void loadsReferencesBitmapSpacesAndUnihexAtVanillaMetrics() throws Exception {
        Path root = temporaryDirectory.resolve("pack");
        Path font = root.resolve("assets/test/font");
        Path textures = root.resolve("assets/test/textures/font");
        Files.createDirectories(font.resolve("include"));
        Files.createDirectories(textures);

        Files.writeString(font.resolve("default.json"), """
                {"providers":[
                  {"type":"reference","id":"test:include/base"},
                  {"type":"unihex","hex_file":"test:font/unifont.zip"}
                ]}
                """);
        Files.writeString(font.resolve("include/base.json"), """
                {"providers":[
                  {"type":"space","advances":{" ":4}},
                  {"type":"bitmap","file":"test:font/ascii.png","ascent":7,"chars":["A"]}
                ]}
                """);
        writeAsciiGlyph(textures.resolve("ascii.png"));
        writeUnihex(font.resolve("unifont.zip"));

        FontRegistry registry = new FontRegistry();
        registry.loadRoot(root);
        MinecraftFont minecraftFont = registry.get(new Key("test", "default"));

        assertEquals(4, minecraftFont.width(" "));
        assertTrue(minecraftFont.width("A") < minecraftFont.width("中"));
        MinecraftFont.Raster raster = minecraftFont.renderText("A 中", 200,
                0xffffffff, 0, false, 0);
        assertEquals(10, raster.logicalHeight());
        assertEquals(20, raster.image().getHeight());
        assertTrue(nonTransparentPixels(raster.image()) > 40);
    }

    @Test
    void keepsTheFirstResourcePackDefinition() throws Exception {
        Path first = definitionPack("first", 3);
        Path second = definitionPack("second", 9);
        FontRegistry registry = new FontRegistry();
        registry.loadRoot(first);
        registry.loadRoot(second);

        assertEquals(3, registry.get(new Key("test", "default")).width(" "));
    }

    private Path definitionPack(String name, int advance) throws IOException {
        Path root = temporaryDirectory.resolve(name);
        Path font = root.resolve("assets/test/font");
        Files.createDirectories(font);
        Files.writeString(font.resolve("default.json"),
                "{\"providers\":[{\"type\":\"space\",\"advances\":{\" \":" + advance + "}}]}");
        return root;
    }

    private static void writeAsciiGlyph(Path file) throws IOException {
        BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        for (int y = 1; y < 8; y++) {
            image.setRGB(1, y, 0xffffffff);
            image.setRGB(5, y, 0xffffffff);
        }
        for (int x = 1; x <= 5; x++) {
            image.setRGB(x, 1, 0xffffffff);
            image.setRGB(x, 4, 0xffffffff);
        }
        ImageIO.write(image, "png", file.toFile());
    }

    private static void writeUnihex(Path file) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file))) {
            zip.putNextEntry(new ZipEntry("test.hex"));
            zip.write(("4E2D:" +
                    "0180".repeat(3) + "7FFE" + "0180".repeat(8) + "7FFE" + "0180".repeat(3) +
                    "\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            zip.closeEntry();
        }
    }

    private static int nonTransparentPixels(BufferedImage image) {
        int result = 0;
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++)
                if ((image.getRGB(x, y) >>> 24) != 0) result++;
        return result;
    }
}
