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
import de.bluecolored.bluemap.core.map.hires.entity.ResourceModelRenderer;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;

/** Renders the static geometry of an ItemStack without applying a display context. */
public final class StaticItemRenderer {
    private final ResourcePack resourcePack;
    private final ResourceModelRenderer resourceModelRenderer;
    private final ItemModelResolver itemModelResolver;
    private final GeneratedItemRenderer generatedItemRenderer;
    private final SpecialItemRenderer specialItemRenderer;

    public StaticItemRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings renderSettings) {
        this.resourcePack = resourcePack;
        this.resourceModelRenderer = new ResourceModelRenderer(resourcePack, textureGallery, renderSettings);
        this.itemModelResolver = new ItemModelResolver(resourcePack);
        this.generatedItemRenderer = new GeneratedItemRenderer(resourcePack, textureGallery);
        this.specialItemRenderer = new SpecialItemRenderer(resourcePack, textureGallery, renderSettings);
    }

    public boolean render(Entity entity, BlockNeighborhood block, ItemStackData item, TileModelView target) {
        return render(entity, block, item, "fixed", target);
    }

    public boolean render(Entity entity, BlockNeighborhood block, ItemStackData item, String displayContext, TileModelView target) {
        int start = target.getTileModel().size();
        for (ItemModelResolver.ResolvedModel resolved : itemModelResolver.resolveDetailed(item, displayContext)) {
            Model model = resourcePack.getModels().get(resolved.path());
            if (model == null) continue;
            int modelStart = target.getTileModel().size();
            if (resolved.special() != null) {
                specialItemRenderer.render(entity, block, item, resolved, target.initialize());
            } else if (model.getElements() != null) {
                resourceModelRenderer.render(entity, block, model,
                        (index, color) -> GeneratedItemRenderer.setTintColor(resolved.tints(), index, item, color),
                        target.initialize());
            } else {
                generatedItemRenderer.render(model, resolved.tints(), item,
                        block.getSunLightLevel(), block.getBlockLightLevel(), target.initialize());
            }
            applyDisplayTransform(model, displayContext, target.initialize(modelStart));
        }
        target.initialize(start);
        return target.getSize() > 0;
    }

    static void applyDisplayTransform(Model model, String context, TileModelView target) {
        if (context == null) return;
        // Item definitions use third_person_right_hand, whereas legacy model
        // display transforms use thirdperson_righthand (also on 1.21.1).
        String key = switch (context) {
            case "third_person_right_hand" -> "thirdperson_righthand";
            case "third_person_left_hand" -> "thirdperson_lefthand";
            case "first_person_right_hand" -> "firstperson_righthand";
            case "first_person_left_hand" -> "firstperson_lefthand";
            default -> context;
        };
        Model.DisplayTransform transform = model.getDisplay().get(key);
        if (transform == null && key.endsWith("lefthand"))
            transform = model.getDisplay().get(key.replace("lefthand", "righthand"));
        if (transform == null) return;
        float[] scale = vector(transform.getScale(), 1f, 1f, 1f);
        float[] rotation = vector(transform.getRotation(), 0f, 0f, 0f);
        float[] translation = vector(transform.getTranslation(), 0f, 0f, 0f);
        boolean left = key.endsWith("lefthand");
        // Item-model display transforms use the center of the 0..1 model as
        // their pivot. Applying them around the block origin shifts every
        // scaled or rotated item inside item frames and item displays.
        target.translate(-0.5f, -0.5f, -0.5f)
                .scale(scale[0], scale[1], scale[2])
                .rotateXYZ(rotation[0], left ? -rotation[1] : rotation[1], left ? -rotation[2] : rotation[2])
                .translate(
                        0.5f + (left ? -translation[0] : translation[0]) / 16f,
                        0.5f + translation[1] / 16f,
                        0.5f + translation[2] / 16f
                );
    }

    private static float[] vector(float[] value, float x, float y, float z) {
        return value != null && value.length >= 3 ? value : new float[]{x, y, z};
    }
}
