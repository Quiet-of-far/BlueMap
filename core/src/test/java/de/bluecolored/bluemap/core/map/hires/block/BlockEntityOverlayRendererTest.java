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
package de.bluecolored.bluemap.core.map.hires.block;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.bluecolored.bluemap.core.util.Key;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockEntityOverlayRendererTest {

    @Test
    void extractsStandingAndWallBannerBaseColors() {
        assertEquals("white", BlockEntityOverlayRenderer.bannerBaseName("white_banner"));
        assertEquals("light_blue", BlockEntityOverlayRenderer.bannerBaseName("light_blue_wall_banner"));
    }

    @Test
    void preservesCustomBannerPatternNamespaces() {
        assertEquals(new Key("example", "crest"),
                BlockEntityOverlayRenderer.patternAsset(Map.of("asset_id", "example:crest")));
        assertEquals(Key.minecraft("stripe_bottom"), BlockEntityOverlayRenderer.patternAsset("bs"));
    }

    @Test
    void onlyOverridesTintedBannerClothWhenAPatternMaterialExists() {
        assertFalse(ResourceModelRenderer.usesBannerMaterial(-1, 0));
        assertFalse(ResourceModelRenderer.usesBannerMaterial(12, -1));
        assertTrue(ResourceModelRenderer.usesBannerMaterial(12, 0));
    }

    @Test
    void enchantingTableBookUsesAllVanillaModelPartsAndUvSlots() throws Exception {
        Path path = Path.of("src/main/resourceExtensions/assets/minecraft/models/entity/generated/overlays/enchanting_table_book.json");
        if (!Files.exists(path)) path = Path.of("core").resolve(path);
        JsonObject book = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        assertEquals(7, book.getAsJsonArray("elements").size());
        boolean hasSeam = false;
        for (var value : book.getAsJsonArray("elements"))
            hasSeam |= "seam".equals(value.getAsJsonObject().get("name").getAsString());
        assertTrue(hasSeam);
        assertEquals(64, book.getAsJsonArray("texture_size").get(0).getAsInt());
        assertEquals(32, book.getAsJsonArray("texture_size").get(1).getAsInt());
    }
}
