/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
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

/** Renders the persisted item stack of a dropped-item entity. */
public class DroppedItemRenderer implements EntityRenderer {
    private final StaticItemRenderer itemRenderer;

    public DroppedItemRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings settings) {
        this.itemRenderer = new StaticItemRenderer(resourcePack, textureGallery, settings);
    }

    @Override
    public void render(Entity entity, BlockNeighborhood block, Part part, TileModelView model) {
        if (!(entity instanceof DroppedItem dropped)) return;
        ItemStackData stack = dropped.stack();
        if (stack == null) stack = defaultProjectile(entity.getId().getValue());
        if (stack == null) return;
        int start = model.getTileModel().size();
        if (itemRenderer.render(entity, block, stack, "ground", model.initialize())) {
            model.initialize(start).translate(-0.5f, -0.5f, -0.5f)
                    .scale(0.65f, 0.65f, 0.65f).translate(0f, 0.18f, 0f);
        }
        if (part.isTransformed()) model.transform(part.getTransformMatrix());
    }

    private static ItemStackData defaultProjectile(String id) {
        String item = switch (id) {
            case "arrow", "spectral_arrow", "trident", "snowball", "egg", "ender_pearl",
                 "eye_of_ender", "wind_charge", "experience_bottle" -> id;
            case "breeze_wind_charge" -> "wind_charge";
            case "fireball", "small_fireball", "dragon_fireball" -> "fire_charge";
            case "potion" -> "splash_potion";
            default -> null;
        };
        return item == null ? null : new ItemStackData(Key.minecraft(item));
    }
}
