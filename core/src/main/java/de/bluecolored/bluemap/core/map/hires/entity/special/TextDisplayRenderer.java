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

import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.RenderSettings;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.map.hires.entity.EntityRenderer;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.entitystate.Part;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.font.MinecraftFont;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.core.world.mca.entity.TextDisplayEntity;

import java.awt.image.BufferedImage;

public class TextDisplayRenderer implements EntityRenderer {
    private final TextureGallery textureGallery;
    private final MinecraftFont font;

    public TextDisplayRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings renderSettings) {
        this.textureGallery = textureGallery;
        this.font = resourcePack.getFonts().getDefault();
    }

    @Override
    public void render(Entity entity, BlockNeighborhood block, Part ignored, TileModelView model) {
        if (!(entity instanceof TextDisplayEntity display)) return;
        String text = SpecialEntityRenderUtil.plainText(display.getText());
        int alpha = display.getTextOpacity() < 0 ? 255 : Byte.toUnsignedInt(display.getTextOpacity());
        int foreground = alpha << 24 | 0x00ffffff;
        int background = display.usesDefaultBackground() ? 0x40000000 : display.getBackground();
        int alignment = display.isLeftAligned() ? -1 : display.isRightAligned() ? 1 : 0;
        try {
            MinecraftFont.Raster raster = SpecialEntityRenderUtil.renderText(font, text,
                    display.getLineWidth(), foreground, background, display.isShadowed(), alignment);
            BufferedImage image = raster.image();
            int material = SpecialEntityRenderUtil.registerTexture(textureGallery, "text", image);
            float scale = 0.025f;
            float width = raster.logicalWidth() * scale;
            float height = raster.logicalHeight() * scale;
            int sky = display.skyLight(block.getSunLightLevel());
            int light = display.blockLight(block.getBlockLightLevel());
            SpecialEntityRenderUtil.addDoubleSidedQuad(model, material, -width / 2f, -height / 2f,
                    width / 2f, height / 2f, 0f, sky, light);
            display.applyTransformation(model);
        } catch (Exception renderException) {}
    }
}
