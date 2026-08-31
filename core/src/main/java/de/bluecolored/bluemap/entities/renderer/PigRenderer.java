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
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.entitystate.Part;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.entities.entity.Pig;

import java.util.List;
import java.util.Map;

public class PigRenderer extends CustomResourceModelRenderer {

    public PigRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings renderSettings) {
        super(resourcePack, textureGallery, renderSettings);
    }

    @Override
    public void render(Entity entity, BlockNeighborhood block, Part part, TileModelView tileModel) {
        if (!(entity instanceof Pig pig)) return;

        String fallbackPath = ageVariantModelPath("entity/pig/", pig.getAge(), "");
        String modelPath = ageVariantModelPath("entity/pig/", pig.getAge(), pig.getRawVariant());
        // Pig variants were introduced after 1.21.1. The legacy model also has
        // the old 64x32 UV layout, so do not use the modern model with a
        // legacy texture merely because the model itself is bundled.
        if (getTextureGallery().contains(Key.minecraft("entity/pig/pig"))) {
            String legacyPath = "entity/pig/legacy_" + (pig.getAge() < 0 ? "baby" : "adult");
            modelPath = legacyPath;
            fallbackPath = legacyPath;
        }
        Model model = resolveModel(entity, modelPath, fallbackPath);

        // render chosen model
        // the base model has no variant texture; fall back to the legacy texture on old packs
        super.render(entity, block, model, TintColorProvider.NO_TINT,
                Map.of("0", List.of(
                        Key.minecraft("entity/pig/pig"),
                        Key.minecraft("entity/pig/temperate_pig")
                )), tileModel);

        // apply part transform
        if (part.isTransformed())
            tileModel.transform(part.getTransformMatrix());
    }

}
