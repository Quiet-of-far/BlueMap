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
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;
import de.bluecolored.bluemap.core.world.mca.entity.MCAEntity;
import de.bluecolored.bluemap.entities.entity.AgeEntity;
import de.bluecolored.bluemap.entities.entity.SnowGolem;
import de.bluecolored.bluemap.entities.entity.VanillaMob;
import de.bluecolored.bluemap.entities.entity.Zombie;

import java.util.Set;

/** Renders persistent held items and item-like mob feature layers. */
public final class MobEquipmentRenderer {
    private static final Set<String> HUMANOIDS = Set.of(
            "zombie", "husk", "drowned", "skeleton", "stray", "bogged", "parched",
            "wither_skeleton", "zombie_villager", "zombified_piglin", "piglin",
            "piglin_brute", "pillager", "vindicator", "evoker", "illusioner", "witch", "armor_stand"
    );

    private final StaticItemRenderer itemRenderer;

    public MobEquipmentRenderer(ResourcePack resourcePack, TextureGallery textureGallery,
                                RenderSettings renderSettings) {
        this.itemRenderer = new StaticItemRenderer(resourcePack, textureGallery, renderSettings);
    }

    public void render(Entity entity, BlockNeighborhood block, TileModelView model) {
        if (!(entity instanceof MCAEntity mca)) return;
        String id = entity.getId().getValue();
        if (HUMANOIDS.contains(id)) renderHands(entity, mca, block, model);
        if (entity instanceof SnowGolem golem && golem.isHasPumpkin())
            renderHeadBlock(entity, block, model, Key.minecraft("carved_pumpkin"));
        if ("mooshroom".equals(id)) renderMooshrooms(entity, block, model,
                entity instanceof VanillaMob mob && "brown".equals(mob.variantName())
                        ? Key.minecraft("brown_mushroom") : Key.minecraft("red_mushroom"));
    }

    private void renderHands(Entity entity, MCAEntity mca, BlockNeighborhood block, TileModelView model) {
        ItemStackData main = mca.getEquipmentItem("mainhand");
        ItemStackData off = mca.getEquipmentItem("offhand");
        if (mca.isLeftHanded()) {
            renderHand(entity, block, model, main, false);
            renderHand(entity, block, model, off, true);
        } else {
            renderHand(entity, block, model, main, true);
            renderHand(entity, block, model, off, false);
        }
    }

    private void renderHand(Entity entity, BlockNeighborhood block, TileModelView model,
                            ItemStackData item, boolean right) {
        if (item == null) return;
        int start = model.getTileModel().size();
        String context = right ? "third_person_right_hand" : "third_person_left_hand";
        if (!itemRenderer.render(entity, block, item, context, model.initialize())) return;

        float scale = isBaby(entity) ? 0.32f : 0.48f;
        float x = (right ? -0.36f : 0.36f) * (isBaby(entity) ? 0.55f : 1f);
        float y = isBaby(entity) ? 0.58f : 1.03f;
        model.initialize(start)
                .translate(-0.5f, -0.5f, -0.5f)
                .scale(scale, scale, scale)
                .rotate(right ? -12f : 12f, 0f, 0f, 1f)
                .translate(x, y, -0.16f);
    }

    private void renderHeadBlock(Entity entity, BlockNeighborhood block, TileModelView model, Key itemId) {
        int start = model.getTileModel().size();
        if (!itemRenderer.render(entity, block, new ItemStackData(itemId), "head", model.initialize())) return;
        model.initialize(start).translate(-0.5f, -0.5f, -0.5f)
                .scale(0.72f, 0.72f, 0.72f).translate(0f, 1.58f, 0f);
    }

    private void renderMooshrooms(Entity entity, BlockNeighborhood block, TileModelView model, Key mushroom) {
        renderAttachment(entity, block, model, mushroom, 0.42f, 0f, 1.28f, 0.18f, 0f);
        renderAttachment(entity, block, model, mushroom, 0.42f, 0f, 1.27f, 0.63f, 180f);
        renderAttachment(entity, block, model, mushroom, 0.34f, 0f, 1.13f, -0.62f, -25f);
    }

    private void renderAttachment(Entity entity, BlockNeighborhood block, TileModelView model, Key itemId,
                                  float scale, float x, float y, float z, float yaw) {
        int start = model.getTileModel().size();
        if (!itemRenderer.render(entity, block, new ItemStackData(itemId), "fixed", model.initialize())) return;
        model.initialize(start).translate(-0.5f, -0.5f, -0.5f).scale(scale, scale, scale)
                .rotate(yaw, 0f, 1f, 0f).translate(x, y, z);
    }

    private static boolean isBaby(Entity entity) {
        if (entity instanceof VanillaMob mob) return mob.isBabyState();
        if (entity instanceof Zombie zombie) return zombie.isBaby();
        return entity instanceof AgeEntity age && age.getAge() < 0;
    }
}
