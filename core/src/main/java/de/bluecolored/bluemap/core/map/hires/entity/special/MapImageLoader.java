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

import de.bluecolored.bluemap.core.storage.compression.Compression;
import de.bluecolored.bluemap.core.world.World;
import de.bluecolored.bluemap.core.world.mca.MCAUtil;
import de.bluecolored.bluemap.core.world.mca.MCAWorld;
import lombok.Getter;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

final class MapImageLoader {

    private static final int[] BASE_COLORS = {
            0x000000,0x7FB238,0xF7E9A3,0xC7C7C7,0xFF0000,0xA0A0FF,0xA7A7A7,0x007C00,
            0xFFFFFF,0xA4A8B8,0x976D4D,0x707070,0x4040FF,0x8F7748,0xFFFCF5,0xD87F33,
            0xB24CD8,0x6699D8,0xE5E533,0x7FCC19,0xF27FA5,0x4C4C4C,0x999999,0x4C7F99,
            0x7F3FB2,0x334CB2,0x664C33,0x667F33,0x993333,0x191919,0xFAEE4D,0x5CDBD5,
            0x4A80FF,0x00D93A,0x815631,0x700200,0xD1B1A1,0x9F5224,0x95576C,0x706C8A,
            0xBA8524,0x677535,0xA04D4E,0x392923,0x876B62,0x575C5C,0x7A4958,0x4C3E5C,
            0x4C3223,0x4C522A,0x8E3C2E,0x251610,0xBD3031,0x943F61,0x5C191D,0x167E86,
            0x3A8E8C,0x562C3E,0x14B485,0x646464,0xD8AF93,0x7FA796,0x000000,0x000000
    };
    private static final int[] SHADES = {180, 220, 255, 135};

    private MapImageLoader() {}

    static BufferedImage load(World world, int mapId) throws IOException {
        if (!(world instanceof MCAWorld mcaWorld) || mapId < 0) return null;
        Path path = mcaWorld.getWorldFolder().resolve("data/map_" + mapId + ".dat");
        if (!Files.isRegularFile(path)) return null;

        MapFile file;
        try (InputStream in = Compression.GZIP.decompress(Files.newInputStream(path))) {
            synchronized (MCAUtil.BLUENBT) {
                file = MCAUtil.BLUENBT.read(in, MapFile.class);
            }
        }
        if (file == null || file.data == null || file.data.colors == null) return null;

        int width = file.data.width > 0 ? file.data.width : 128;
        int height = file.data.height > 0 ? file.data.height : 128;
        if (file.data.colors.length < width * height) return null;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int value = Byte.toUnsignedInt(file.data.colors[y * width + x]);
                int baseIndex = value >> 2;
                if (baseIndex == 0 || baseIndex >= BASE_COLORS.length) {
                    image.setRGB(x, y, 0x00000000);
                    continue;
                }
                int base = BASE_COLORS[baseIndex];
                int shade = SHADES[value & 3];
                int r = ((base >> 16) & 0xff) * shade / 255;
                int g = ((base >> 8) & 0xff) * shade / 255;
                int b = (base & 0xff) * shade / 255;
                image.setRGB(x, y, 0xff000000 | r << 16 | g << 8 | b);
            }
        }
        return image;
    }

    @SuppressWarnings("FieldMayBeFinal")
    private static class MapFile { Data data; }

    @Getter
    @SuppressWarnings("FieldMayBeFinal")
    private static class Data {
        byte[] colors;
        int width = 128;
        int height = 128;
    }
}
