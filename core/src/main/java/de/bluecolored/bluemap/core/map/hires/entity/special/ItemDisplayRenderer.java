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
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.entitystate.Part;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.core.world.mca.entity.ItemDisplayEntity;
import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;

import java.awt.image.BufferedImage;
import java.util.List;

public class ItemDisplayRenderer implements EntityRenderer {
    private final ResourcePack resourcePack;
    private final TextureGallery textureGallery;
    private final ResourceModelRenderer renderer;
    private final ItemModelResolver itemModelResolver;
    private final GeneratedItemRenderer generatedItemRenderer;

    public ItemDisplayRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings renderSettings) {
        this.resourcePack = resourcePack;
        this.textureGallery = textureGallery;
        this.renderer = new ResourceModelRenderer(resourcePack, textureGallery, renderSettings);
        this.itemModelResolver = new ItemModelResolver(resourcePack);
        this.generatedItemRenderer = new GeneratedItemRenderer(resourcePack, textureGallery);
    }

    @Override
    public void render(Entity entity, BlockNeighborhood block, Part ignored, TileModelView model) {
        if (!(entity instanceof ItemDisplayEntity display)) return;
        int start = model.getStart();
        ItemStackData item = display.getItem();
        if (item != null && Key.minecraft("filled_map").equals(item.getId())) {
            renderMap(item, block, model);
        } else if (item != null && item.getId() != null) {
            List<ItemModelResolver.ResolvedModel> itemModels = itemModelResolver.resolveDetailed(item);
            for (ItemModelResolver.ResolvedModel itemModel : itemModels) {
                Model modelResource = resourcePack.getModels().get(itemModel.path());
                if (modelResource == null) continue;
                if (modelResource.getElements() != null) {
                    renderer.render(entity, block, modelResource,
                            (index, color) -> GeneratedItemRenderer.setTintColor(itemModel.tints(), index, item, color),
                            model);
                } else {
                    generatedItemRenderer.render(modelResource, itemModel.tints(), item,
                            block.getSunLightLevel(), block.getBlockLightLevel(), model);
                }
            }
            if (!itemModels.isEmpty() && model.getTileModel().size() > start) {
                // Resource models use block coordinates (0..1), while the item
                // renderer and display transformations use a centered origin.
                model.initialize(start);
                model.translate(-0.5f, -0.5f, -0.5f);
            } else {
                Logger.global.noFloodWarning("missing-item-display-model-" + item.getId().getFormatted(),
                        "No static item model could be resolved for item display: " + item.getId());
            }
        }
        model.initialize(start);
        applyDisplayContext(display.getItemDisplay(), model);
        // Vanilla applies this correction outside the selected item-display
        // context (since 23w16a).
        model.rotate(180f, 0f, 1f, 0f);
        display.applyTransformation(model);
    }

    private void renderMap(ItemStackData item, BlockNeighborhood block, TileModelView model) {
        try {
            BufferedImage image = MapImageLoader.load(block.getWorld(), item.mapId());
            if (image == null) return;
            int material = SpecialEntityRenderUtil.registerTexture(textureGallery, "map", image);
            SpecialEntityRenderUtil.addDoubleSidedQuad(model, material, -0.5f, -0.5f, 0.5f, 0.5f, 0f,
                    block.getSunLightLevel(), block.getBlockLightLevel());
        } catch (Exception ignored) {}
    }

    private static void applyDisplayContext(String context, TileModelView model) {
        if (context == null) return;
        switch (context) {
            case "ground" -> model.scale(0.5f, 0.5f, 0.5f).translate(0f, 0.25f, 0f);
            case "fixed" -> model.rotateYXZ(0f, 180f, 0f).translate(0f, 0f, 0.4375f);
            case "head" -> model.translate(0f, 0.75f, 0f);
            case "gui" -> model.rotateYXZ(30f, 225f, 0f).scale(0.625f, 0.625f, 0.625f);
            default -> { }
        }
    }
}
