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
package de.bluecolored.bluemap.core.map.hires.entity;

import com.flowpowered.math.vector.Vector2f;
import com.flowpowered.math.vector.Vector3d;
import com.flowpowered.math.vector.Vector3i;
import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.ArrayTileModel;
import de.bluecolored.bluemap.core.map.hires.MaxCapacityReachedException;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.resources.pack.PackVersion;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EntityRenderPassTest {

    @Test
    void rollsBackBrokenEntityAndAllowsFollowingEntity() {
        ResourcePack pack = new ResourcePack(new PackVersion(34, 0));
        EntityModelRenderer renderer = new EntityModelRenderer(pack, new TextureGallery(), null) {
            @Override
            public void render(Entity entity, BlockNeighborhood block, TileModelView model) {
                model.add(1);
                if (entity.getId().equals(Key.minecraft("broken")))
                    throw new IllegalStateException("broken fixture");
            }
        };
        EntityRenderPass pass = new EntityRenderPass(pack, null, renderer);
        ArrayTileModel model = new ArrayTileModel(2);
        TileModelView view = new TileModelView(model);

        pass.renderEntity(entity("broken"), null, Vector3i.ZERO, view);
        assertEquals(0, model.size());

        pass.renderEntity(entity("healthy"), null, Vector3i.ZERO, view);
        assertEquals(1, model.size());
    }

    @Test
    void preservesCapacityException() {
        ResourcePack pack = new ResourcePack(new PackVersion(34, 0));
        EntityModelRenderer renderer = new EntityModelRenderer(pack, new TextureGallery(), null) {
            @Override
            public void render(Entity entity, BlockNeighborhood block, TileModelView model) {
                throw new MaxCapacityReachedException("capacity fixture");
            }
        };
        EntityRenderPass pass = new EntityRenderPass(pack, null, renderer);

        assertThrows(MaxCapacityReachedException.class, () -> pass.renderEntity(
                entity("large"), null, Vector3i.ZERO,
                new TileModelView(new ArrayTileModel(1))
        ));
    }

    private static Entity entity(String id) {
        return new Entity() {
            @Override public Key getId() { return Key.minecraft(id); }
            @Override public UUID getUuid() { return new UUID(0, 0); }
            @Override public Object getCustomName() { return null; }
            @Override public boolean isCustomNameVisible() { return false; }
            @Override public Vector3d getPos() { return Vector3d.ZERO; }
            @Override public Vector3d getMotion() { return Vector3d.ZERO; }
            @Override public Vector2f getRotation() { return Vector2f.ZERO; }
        };
    }
}
