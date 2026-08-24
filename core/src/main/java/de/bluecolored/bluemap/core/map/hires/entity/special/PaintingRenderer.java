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
import de.bluecolored.bluemap.core.resources.pack.resourcepack.PaintingVariant;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.entitystate.Part;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.core.world.mca.entity.PaintingEntity;

import java.util.Map;

public class PaintingRenderer implements EntityRenderer {
    private static final Map<String, int[]> VANILLA_SIZES = Map.ofEntries(
            Map.entry("kebab", size(1,1)), Map.entry("aztec", size(1,1)), Map.entry("alban", size(1,1)),
            Map.entry("aztec2", size(1,1)), Map.entry("bomb", size(1,1)), Map.entry("plant", size(1,1)),
            Map.entry("wasteland", size(1,1)), Map.entry("pool", size(2,1)), Map.entry("courbet", size(2,1)),
            Map.entry("sea", size(2,1)), Map.entry("sunset", size(2,1)), Map.entry("creebet", size(2,1)),
            Map.entry("wanderer", size(1,2)), Map.entry("graham", size(1,2)), Map.entry("match", size(2,2)),
            Map.entry("bust", size(2,2)), Map.entry("stage", size(2,2)), Map.entry("void", size(2,2)),
            Map.entry("skull_and_roses", size(2,2)), Map.entry("wither", size(2,2)), Map.entry("fighters", size(4,2)),
            Map.entry("pointer", size(4,4)), Map.entry("pigscene", size(4,4)), Map.entry("burning_skull", size(4,4)),
            Map.entry("skeleton", size(4,3)), Map.entry("donkey_kong", size(4,3)), Map.entry("earth", size(2,2)),
            Map.entry("wind", size(2,2)), Map.entry("water", size(2,2)), Map.entry("fire", size(2,2)),
            Map.entry("meditative", size(1,1)), Map.entry("prairie_ride", size(1,2)), Map.entry("unpacked", size(4,4))
    );

    private final TextureGallery textureGallery;
    private final ResourcePack resourcePack;

    public PaintingRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings renderSettings) {
        this.resourcePack = resourcePack;
        this.textureGallery = textureGallery;
    }

    @Override
    public void render(Entity entity, BlockNeighborhood block, Part ignored, TileModelView model) {
        if (!(entity instanceof PaintingEntity painting)) return;
        String id = painting.variantId();
        Key key = Key.parse(id);
        String value = key.getValue();
        PaintingVariant variant = resourcePack.getPaintingVariants().get(key);
        int[] fallbackSize = VANILLA_SIZES.getOrDefault(value, size(1, 1));
        float width = variant == null ? fallbackSize[0] : Math.max(1, variant.getWidth());
        float height = variant == null ? fallbackSize[1] : Math.max(1, variant.getHeight());
        Key asset = variant == null || variant.getAssetId() == null ? key : variant.getAssetId();
        int material = textureGallery.get(new Key(asset.getNamespace(), "painting/" + asset.getValue()));
        SpecialEntityRenderUtil.addDoubleSidedQuad(model, material, -width / 2f, -height / 2f,
                width / 2f, height / 2f, 0f, block.getSunLightLevel(), block.getBlockLightLevel());
        ItemFrameRenderer.orient(model, painting.getFacing());
    }

    private static int[] size(int width, int height) { return new int[]{width, height}; }
}
