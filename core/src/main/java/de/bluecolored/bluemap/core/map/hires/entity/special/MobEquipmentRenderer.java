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
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.BlockState;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;
import de.bluecolored.bluemap.core.world.mca.entity.MCAEntity;
import de.bluecolored.bluemap.entities.entity.SnowGolem;
import de.bluecolored.bluemap.entities.entity.VanillaMob;
import de.bluecolored.bluemap.entities.model.EntitySkeleton;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;

import java.util.Set;

/** Renders persistent held items and item-like mob feature layers. */
public final class MobEquipmentRenderer {
    private static final Set<String> HUMANOIDS = Set.of(
            "zombie", "husk", "drowned", "skeleton", "stray", "bogged", "parched",
            "wither_skeleton", "zombie_villager", "zombified_piglin", "piglin",
            "piglin_brute", "pillager", "vindicator", "evoker", "illusioner", "witch", "armor_stand"
    );

    private final StaticItemRenderer itemRenderer;
    private final BlockStateModelRenderer blockRenderer;
    private final ResourcePack resourcePack;

    public MobEquipmentRenderer(ResourcePack resourcePack, TextureGallery textureGallery,
                                RenderSettings renderSettings) {
        this.itemRenderer = new StaticItemRenderer(resourcePack, textureGallery, renderSettings);
        this.blockRenderer = new BlockStateModelRenderer(resourcePack, textureGallery, renderSettings);
        this.resourcePack = resourcePack;
    }

    public void render(Entity entity, BlockNeighborhood block, TileModelView model) {
        if (!(entity instanceof MCAEntity mca)) return;
        String id = entity.getId().getValue();
        if (HUMANOIDS.contains(id)) renderHands(entity, mca, block, model);
        if (entity instanceof SnowGolem golem && golem.isHasPumpkin())
            renderHeadBlock(entity, block, model, Key.minecraft("carved_pumpkin"));
        if ("mooshroom".equals(id) && entity instanceof VanillaMob mob
                && !mob.isSheared() && !mob.isBabyState()) {
            renderMooshrooms(entity, block, model,
                    "brown".equals(mob.variantName())
                            ? Key.minecraft("brown_mushroom") : Key.minecraft("red_mushroom"));
        }
    }

    private void renderHands(Entity entity, MCAEntity mca, BlockNeighborhood block, TileModelView model) {
        if (entity instanceof VanillaMob mob && !showsHeldItems(entity.getId().getValue(), mob)) return;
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

        EntitySkeleton.Bone hand = handBone(entity, right);
        if (hand == null) {
            model.reset();
            return;
        }

        // Vanilla ItemInHandLayer: ModelPart.translateAndRotate, X -90, Y 180,
        // then the handed offset. The generated bone already contains the model's
        // parent transforms and the ModelPart-to-BlueMap Y reflection.
        // PoseStack post-multiplies these transforms. TileModelView applies
        // transforms directly to vertices, therefore they must be issued in
        // reverse order. Building one MatrixM4f with its pre-multiply helpers
        // used to move the item behind and below the entity.
        applyHandAttachment(model.initialize(start), hand, right);
        if (entity instanceof de.bluecolored.bluemap.entities.entity.ZombieVillager villager) {
            float scale = villager.getAge() < 0 ? .46875f : .9375f;
            model.scale(scale, scale, scale);
        } else if (entity instanceof VanillaMob mob && mob.isBabyState()) {
            model.scale(.5f, .5f, .5f);
        }
    }

    /** Applies the 1.21.1 ItemInHandLayer transform in BlueMap coordinates. */
    public static void applyHandAttachment(TileModelView model, EntitySkeleton.Bone hand, boolean right) {
        model
                .translate(-0.5f, -0.5f, -0.5f)
                .translate(right ? 1f / 16f : -1f / 16f, 0.125f, -0.625f)
                .rotate(180f, 0f, 1f, 0f)
                .rotate(-90f, 1f, 0f, 0f)
                // Bone matrix ends in Fy to accept reflected cuboids, but an
                // item is not a reflected cuboid: cancel that Fy explicitly.
                .scale(1f, -1f, 1f)
                .transform(hand.blockTransform())
                .invertOrientation();
    }

    private EntitySkeleton.Bone handBone(Entity entity, boolean right) {
        String id = entity.getId().getValue();
        Model source = new ResourcePath<Model>(Key.MINECRAFT_NAMESPACE, "entity/generated/" + id)
                .getResource(resourcePack.getModels()::get);
        if (source == null) return null;
        EntitySkeleton.Bone bone = EntitySkeleton.fromModel(source).bone(right ? "right_arm" : "left_arm");
        if (bone != null && Set.of("skeleton", "stray", "bogged", "wither_skeleton").contains(id)) {
            // SkeletonModel.translateToHand shifts the slim arm by one model pixel.
            bone.transform().m03 += (right ? 1 : -1) * (id.equals("wither_skeleton") ? 1.2f : 1f);
        }
        return bone;
    }

    private void renderHeadBlock(Entity entity, BlockNeighborhood block, TileModelView model, Key itemId) {
        int start = model.getTileModel().size();
        if (!itemRenderer.render(entity, block, new ItemStackData(itemId), "head", model.initialize())) return;
        model.initialize(start).translate(-0.5f, -0.5f, -0.5f)
                .scale(0.72f, 0.72f, 0.72f).translate(0f, 1.58f, 0f);
    }

    private void renderMooshrooms(Entity entity, BlockNeighborhood block, TileModelView model, Key mushroom) {
        // MushroomCowMushroomLayer (1.21.1): two back mushrooms and one
        // attached through the head ModelPart. The block model is centred in
        // block coordinates before applying the renderer's source transforms.
        renderBackMushroom(entity, block, model, mushroom, false);
        renderBackMushroom(entity, block, model, mushroom, true);

        EntitySkeleton.Bone head = handBone(entity, "head");
        int start = model.getTileModel().size();
        if (!renderBlock(entity, block, mushroom, model.initialize())) return;
        TileModelView attachment = model.initialize(start)
                .translate(-0.5f, -0.5f, -0.5f)
                .scale(-1f, -1f, 1f)
                .rotate(-78f, 0f, 1f, 0f)
                .translate(0f, -0.7f, -0.2f)
                .scale(1f, -1f, 1f).invertOrientation();
        if (head != null) attachment.transform(head.blockTransform());
    }

    private void renderBackMushroom(Entity entity, BlockNeighborhood block, TileModelView model, Key itemId,
                                    boolean second) {
        int start = model.getTileModel().size();
        if (!renderBlock(entity, block, itemId, model.initialize())) return;
        TileModelView attachment = model.initialize(start)
                .translate(-0.5f, -0.5f, -0.5f)
                .scale(-1f, -1f, 1f)
                .rotate(-48f, 0f, 1f, 0f);
        if (second) attachment.translate(0.1f, 0f, -0.6f).rotate(42f, 0f, 1f, 0f);
        // C * T(.2,-.35,.5) * Ry(...) * S(-1,-1,1) * T(-.5).
        // C is the SAME Ty(24/16) * Fy used by the cow cuboids.
        attachment.translate(0.2f, -0.35f, 0.5f)
                .scale(1f, -1f, 1f).translate(0f, 1.5f, 0f).invertOrientation();
    }

    private EntitySkeleton.Bone handBone(Entity entity, String name) {
        String id = entity.getId().getValue();
        Model source = new ResourcePath<Model>(Key.MINECRAFT_NAMESPACE, "entity/generated/" + id)
                .getResource(resourcePack.getModels()::get);
        return source == null ? null : EntitySkeleton.fromModel(source).bone(name);
    }

    static boolean showsHeldItems(String id, VanillaMob mob) {
        // VindicatorRenderer's item layer is active only while the entity is
        // aggressive. Merely having the normally saved iron axe is not enough.
        return !"vindicator".equals(id) || mob.isAggressiveState();
    }

    private boolean renderBlock(Entity entity, BlockNeighborhood block, Key blockId, TileModelView target) {
        int start = target.getTileModel().size();
        boolean oldCulling = block.isModelFaceCullingEnabled();
        block.setModelFaceCullingEnabled(false);
        block.setIndependentModelLighting(block.getSunLightLevel(), block.getBlockLightLevel());
        try {
            blockRenderer.render(block, new BlockState(blockId), target.initialize(), new de.bluecolored.bluemap.core.util.math.Color());
        } finally {
            block.clearIndependentModelLighting();
            block.setModelFaceCullingEnabled(oldCulling);
        }
        target.initialize(start);
        return target.getSize() > 0;
    }
}
