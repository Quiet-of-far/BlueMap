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

import com.google.gson.JsonParser;
import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.ArrayTileModel;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.PackVersion;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.TextureVariable;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.Texture;
import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneratedItemRendererTest {

    @Test
    void buildsFrontBackAndOutwardSilhouetteEdges() throws Exception {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 2; y++) for (int x = 0; x < 2; x++) image.setRGB(x, y, 0xffffffff);
        ArrayTileModel model = new ArrayTileModel(12);

        GeneratedItemRenderer.renderLayer(new TileModelView(model), 3, image, 0xffffff, 0, 15, 7);

        assertEquals(12, model.size()); // 4 front/back + 4 merged boundary quads
        float[] positions = floats(model, "position");
        for (int face = 0; face < model.size(); face++) {
            int offset = face * 9;
            float ax=positions[offset], ay=positions[offset+1], az=positions[offset+2];
            float bx=positions[offset+3], by=positions[offset+4], bz=positions[offset+5];
            float cx=positions[offset+6], cy=positions[offset+7], cz=positions[offset+8];
            float nx=(by-ay)*(cz-az)-(bz-az)*(cy-ay);
            float ny=(bz-az)*(cx-ax)-(bx-ax)*(cz-az);
            float nz=(bx-ax)*(cy-ay)-(by-ay)*(cx-ax);
            float centerX=(ax+bx+cx)/3f-0.5f;
            float centerY=(ay+by+cy)/3f-0.5f;
            float centerZ=(az+bz+cz)/3f-0.5f;
            assertTrue(nx*centerX + ny*centerY + nz*centerZ > 0f, "face=" + face);
        }
    }

    @Test
    void rendersGeneratedLayersWithDefinitionTint() throws Exception {
        ResourcePack pack = new ResourcePack(new PackVersion(55, 0));
        ResourcePath<Texture> texturePath = new ResourcePath<>("minecraft:item/potion_overlay");
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, 0xffffffff);
        pack.getTextures().put(texturePath, Texture.from(texturePath, image));
        TextureGallery gallery = new TextureGallery();
        gallery.setSource(pack.getTextures());
        Model generated = new Model(Map.of("layer0", new TextureVariable(texturePath)));
        ArrayTileModel model = new ArrayTileModel(12);
        var tints = JsonParser.parseString("""
                [{"type":"minecraft:potion","default":-13083194}]
                """).getAsJsonArray();

        assertTrue(new GeneratedItemRenderer(pack, gallery).render(
                generated, tints, new ItemStackData(), 15, 8, new TileModelView(model)));
        assertEquals(12, model.size());
        float[] colors = floats(model, "color");
        assertEquals(0x38 / 255f, colors[0], 0.0001f);
        assertEquals(0x5d / 255f, colors[1], 0.0001f);
        assertEquals(0xc6 / 255f, colors[2], 0.0001f);
    }

    private static float[] floats(ArrayTileModel model, String name) throws Exception {
        Field field = ArrayTileModel.class.getDeclaredField(name);
        field.setAccessible(true);
        return (float[]) field.get(model);
    }
}
