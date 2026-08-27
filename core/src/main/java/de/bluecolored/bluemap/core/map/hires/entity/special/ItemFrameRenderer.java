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

import de.bluecolored.bluemap.core.logger.Logger;
import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.RenderSettings;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.map.hires.entity.EntityRenderer;
import de.bluecolored.bluemap.core.map.hires.entity.ResourceModelRenderer;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.entitystate.Part;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.core.world.mca.entity.ItemFrameEntity;
import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;

import java.awt.image.BufferedImage;

public class ItemFrameRenderer implements EntityRenderer {
    private final TextureGallery textureGallery;
    private final ResourceModelRenderer frameRenderer;
    private final StaticItemRenderer itemRenderer;

    public ItemFrameRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings renderSettings) {
        this.textureGallery = textureGallery;
        this.frameRenderer = new ResourceModelRenderer(resourcePack, textureGallery, renderSettings);
        this.itemRenderer = new StaticItemRenderer(resourcePack, textureGallery, renderSettings);
    }

    @Override
    public void render(Entity entity, BlockNeighborhood block, Part ignored, TileModelView model) {
        if (!(entity instanceof ItemFrameEntity frame)) return;
        int modelStart = model.getStart();
        int sky = block.getSunLightLevel();
        int light = Key.minecraft("glow_item_frame").equals(frame.getId()) ? 15 : block.getBlockLightLevel();
        ItemStackData item = frame.getItem();
        boolean map = item != null && Key.minecraft("filled_map").equals(item.getId());
        if (!frame.isInvisible()) {
            ResourcePath<Model> frameModel = frameModel(frame.getId(), map);
            int frameStart = model.getTileModel().size();
            frameRenderer.render(entity, block, new Part(frameModel), model.initialize());
            model.initialize(frameStart).translate(-0.5f, -0.5f, -1f);
            for (int face = frameStart; face < model.getTileModel().size(); face++)
                model.getTileModel().setBlocklight(face, light);
        }

        if (map) {
            try {
                BufferedImage image = MapImageLoader.load(block.getWorld(), item.mapId());
                if (image != null) {
                    int material = SpecialEntityRenderUtil.registerTexture(textureGallery, "map", image);
                    TileModelView mapModel = new TileModelView(model.getTileModel());
                    // Vanilla's map renderer presents the image with U reversed
                    // relative to the generic resource-model quad.
                    SpecialEntityRenderUtil.addDoubleSidedQuadMirroredU(mapModel, material,
                            -0.5f,-0.5f,0.5f,0.5f,mapDepth(frame.isInvisible()),sky,light);
                    mapModel.rotate(mapRotationDegrees(frame.getItemRotation()), 0f, 0f, 1f);
                }
            } catch (Exception ignoredException) {}
        } else if (item != null && item.getId() != null && !Key.minecraft("air").equals(item.getId())) {
            int itemStart = model.getTileModel().size();
            if (itemRenderer.render(entity, block, item, "fixed", model.initialize())) {
                model.initialize(itemStart)
                        .translate(-0.5f, -0.5f, -0.5f)
                        .rotate(180f, 0f, 1f, 0f)
                        .scale(0.5f, 0.5f, 0.5f)
                        .rotate(itemRotationDegrees(frame.getItemRotation()), 0f, 0f, 1f)
                        .translate(0f, 0f, frame.isInvisible() ? -0.01f : -1.5f / 16f);
                for (int face = itemStart; face < model.getTileModel().size(); face++)
                    model.getTileModel().setBlocklight(face, light);
            } else {
                Logger.global.noFloodWarning("missing-item-frame-model-" + item.getId().getFormatted(),
                        "No static item model could be resolved for item frame: " + item.getId());
            }
        }

        // The map uses a child view so its in-plane rotation does not rotate the
        // wooden frame. Refresh this view before applying the entity facing;
        // otherwise the newly appended map faces are left in the XY plane.
        model.initialize(modelStart);
        orient(model, frame.getFacing());
    }

    static void orient(TileModelView model, byte facing) {
        switch (facing) {
            case 0 -> model.rotate(-90f, 1f, 0f, 0f);
            case 1 -> model.rotate(90f, 1f, 0f, 0f);
            case 3 -> model.rotate(180f, 0f, 1f, 0f);
            case 4 -> model.rotate(90f, 0f, 1f, 0f);
            case 5 -> model.rotate(-90f, 0f, 1f, 0f);
            default -> { }
        }
    }

    static float mapRotationDegrees(byte rotation) {
        // Filled maps are the one item-frame item that rotates in quarter turns.
        return 90f * (Byte.toUnsignedInt(rotation) % 4);
    }

    static float itemRotationDegrees(byte rotation) {
        return 45f * (Byte.toUnsignedInt(rotation) % 8);
    }

    static float mapDepth(boolean invisible) {
        return invisible ? 0f : -1.01f / 16f;
    }

    static ResourcePath<Model> frameModel(Key frameId, boolean map) {
        String name = Key.minecraft("glow_item_frame").equals(frameId) ? "glow_item_frame" : "item_frame";
        return new ResourcePath<>(Key.minecraft("block/" + name + (map ? "_map" : "")));
    }
}
