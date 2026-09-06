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
package de.bluecolored.bluemap.entities.renderer;

import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.RenderSettings;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.map.hires.entity.EntityRenderer;
import de.bluecolored.bluemap.core.map.hires.entity.special.StaticItemRenderer;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.entitystate.Part;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.entities.entity.DroppedItem;
import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;
import de.bluecolored.bluemap.core.util.Key;

import java.util.SplittableRandom;

/** Renders the persisted item stack of a dropped-item entity. */
public class DroppedItemRenderer implements EntityRenderer {
    private final StaticItemRenderer itemRenderer;
    private final StaticProjectileRenderer projectileRenderer;

    public DroppedItemRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings settings) {
        this.itemRenderer = new StaticItemRenderer(resourcePack, textureGallery, settings);
        this.projectileRenderer = new StaticProjectileRenderer(resourcePack, textureGallery, settings);
    }

    @Override
    public void render(Entity entity, BlockNeighborhood block, Part part, TileModelView model) {
        if (!(entity instanceof DroppedItem dropped)) return;
        if (!entity.getId().equals(Key.minecraft("item"))) {
            projectileRenderer.render(entity, dropped, block, model);
            if (part.isTransformed()) model.transform(part.getTransformMatrix());
            return;
        }
        ItemStackData stack = dropped.stack();
        if (stack == null) return;
        int start = model.getTileModel().size();
        if (itemRenderer.render(entity, block, stack, "ground", model.initialize())) {
            int faceCount = model.getTileModel().size() - start;
            float yaw = stableYaw(entity);
            model.initialize(start).translate(-0.5f, -0.5f, -0.5f)
                    .rotate(yaw, 0f, 1f, 0f).translate(0f, 0.23f, 0f);
            duplicateCopies(entity, model, start, faceCount, copiesForCount(stack.getCount()));
        }
        if (part.isTransformed()) model.transform(part.getTransformMatrix());
    }

    static int copiesForCount(int count) {
        if (count <= 1) return 1;
        if (count <= 16) return 2;
        if (count <= 32) return 3;
        if (count <= 48) return 4;
        return 5;
    }

    private static float stableYaw(Entity entity) {
        long seed = entity.getUuid() == null ? 0L
                : entity.getUuid().getMostSignificantBits() ^ entity.getUuid().getLeastSignificantBits();
        return new SplittableRandom(seed).nextFloat() * 360f;
    }

    private static void duplicateCopies(Entity entity, TileModelView view, int sourceStart,
                                        int faceCount, int copies) {
        if (faceCount <= 0 || copies <= 1) return;
        long seed = entity.getUuid() == null ? 0L
                : entity.getUuid().getMostSignificantBits() ^ entity.getUuid().getLeastSignificantBits();
        SplittableRandom random = new SplittableRandom(seed ^ 0x5deece66dL);
        for (int copy = 1; copy < copies; copy++) {
            int targetStart = view.getTileModel().add(faceCount);
            for (int face = 0; face < faceCount; face++)
                view.getTileModel().copyFace(sourceStart + face, targetStart + face);
            view.initialize(targetStart)
                    .translate((random.nextFloat() - 0.5f) * 0.16f,
                            (random.nextFloat() - 0.5f) * 0.08f,
                            (random.nextFloat() - 0.5f) * 0.16f);
        }
    }

}
