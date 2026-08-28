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
import de.bluecolored.bluemap.core.map.hires.block.BlockStateModelRenderer;
import de.bluecolored.bluemap.core.map.hires.entity.EntityRenderer;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.entitystate.Part;
import de.bluecolored.bluemap.core.util.math.Color;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.core.world.mca.entity.BlockDisplayEntity;

public class BlockDisplayRenderer implements EntityRenderer {
    private final BlockStateModelRenderer renderer;

    public BlockDisplayRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings renderSettings) {
        renderer = new BlockStateModelRenderer(resourcePack, textureGallery, renderSettings);
    }

    @Override
    public void render(Entity entity, BlockNeighborhood block, Part part, TileModelView model) {
        if (!(entity instanceof BlockDisplayEntity display)) return;
        int start = model.getTileModel().size();
        int skyLight = display.skyLight(block.getSunLightLevel());
        int blockLight = display.blockLight(block.getBlockLightLevel());
        block.setIndependentModelLighting(skyLight, blockLight);
        try {
            renderer.render(block, display.getBlockState(), model, new Color());
        } finally {
            block.clearIndependentModelLighting();
        }
        applyDisplayTransformation(display, model, start);
    }

    static void applyDisplayTransformation(BlockDisplayEntity display, TileModelView model, int start) {
        model.initialize(start);
        display.applyTransformation(model);
        // A mirrored transformation flips triangle winding. Correct the
        // winding once instead of emitting an overlapping reverse triangle.
        if (display.hasMirroredTransformation()) model.invertOrientation();
    }
}
