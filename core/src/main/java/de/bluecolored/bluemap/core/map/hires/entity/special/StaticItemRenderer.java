/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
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
final class StaticItemRenderer {
    private final ResourcePack resourcePack;
    private final ResourceModelRenderer resourceModelRenderer;
    private final ItemModelResolver itemModelResolver;
    private final GeneratedItemRenderer generatedItemRenderer;

    StaticItemRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings renderSettings) {
        this.resourcePack = resourcePack;
        this.resourceModelRenderer = new ResourceModelRenderer(resourcePack, textureGallery, renderSettings);
        this.itemModelResolver = new ItemModelResolver(resourcePack);
        this.generatedItemRenderer = new GeneratedItemRenderer(resourcePack, textureGallery);
    }

    boolean render(Entity entity, BlockNeighborhood block, ItemStackData item, TileModelView target) {
        int start = target.getTileModel().size();
        for (ItemModelResolver.ResolvedModel resolved : itemModelResolver.resolveDetailed(item)) {
            Model model = resourcePack.getModels().get(resolved.path());
            if (model == null) continue;
            if (model.getElements() != null) {
                resourceModelRenderer.render(entity, block, model,
                        (index, color) -> GeneratedItemRenderer.setTintColor(resolved.tints(), index, item, color),
                        target.initialize());
            } else {
                generatedItemRenderer.render(model, resolved.tints(), item,
                        block.getSunLightLevel(), block.getBlockLightLevel(), target.initialize());
            }
        }
        target.initialize(start);
        return target.getSize() > 0;
    }
}
