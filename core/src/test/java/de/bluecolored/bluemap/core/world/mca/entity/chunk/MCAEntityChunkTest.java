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
package de.bluecolored.bluemap.core.world.mca.entity.chunk;

import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.mca.entity.BlockDisplayEntity;
import de.bluecolored.bluemap.core.world.mca.entity.ItemFrameEntity;
import de.bluecolored.bluemap.core.world.mca.entity.MCAEntity;
import de.bluecolored.bluemap.core.world.mca.region.MCARegion;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class MCAEntityChunkTest {

    @Test
    void flattensTheFourteenRootAndThirtyFourPassengerDisplayLayout() throws Exception {
        MCAEntity[] roots = entities(14);
        int remainingPassengers = 34;
        for (int i = 0; i < roots.length && remainingPassengers > 0; i++) {
            int count = Math.min(remainingPassengers, i % 4 + 1);
            MCAEntity[] passengers = entities(count);
            setPassengers(roots[i], passengers);
            remainingPassengers -= count;
        }
        if (remainingPassengers > 0)
            setPassengers(roots[13], entities(roots[13].getPassengers().length + remainingPassengers));

        MCAEntityChunk chunk = new MCAEntityChunk();
        chunk.entities = roots;

        assertEquals(48, chunk.getEntities().length);
    }

    @Test
    void supportsMultipleLevelsAndRejectsIdentityCycles() throws Exception {
        MCAEntity root = new MCAEntity();
        MCAEntity child = new MCAEntity();
        MCAEntity grandchild = new MCAEntity();
        setPassengers(root, new Entity[]{child});
        setPassengers(child, new Entity[]{grandchild});
        setPassengers(grandchild, new Entity[]{root});

        MCAEntityChunk chunk = new MCAEntityChunk();
        chunk.entities = new Entity[]{root};

        assertEquals(3, chunk.getEntities().length);
    }

    @Test
    void loadsAllFortyEightDisplayPassengersFromTheLocalRegressionWorld() throws Exception {
        Path regionPath = Path.of("5eMap/entities/r.1.0.mca");
        if (!Files.isRegularFile(regionPath)) regionPath = Path.of("../5eMap/entities/r.1.0.mca");
        assumeTrue(Files.isRegularFile(regionPath), "local 5eMap fixture is not available");

        MCARegion<MCAEntityChunk> region = new MCARegion<>(new MCAEntityChunkLoader(), regionPath);
        int displays = 0;
        for (int chunkX = 44; chunkX <= 46; chunkX++) {
            for (Entity entity : region.loadChunk(chunkX, 13).getEntities()) {
                if (!(entity instanceof BlockDisplayEntity) || entity.getPos() == null) continue;
                double dx = entity.getPos().getX() - 727d;
                double dz = entity.getPos().getZ() - 209d;
                if (dx * dx + dz * dz < 30d * 30d && Math.abs(entity.getPos().getY() - 118d) < 15d)
                    displays++;
            }
        }
        assertEquals(48, displays);
    }

    @Test
    void readsLegacyInvisibleFlagsFromTheLocalMapMosaic() throws Exception {
        Path regionPath = Path.of("5eMap/entities/r.1.0.mca");
        if (!Files.isRegularFile(regionPath)) regionPath = Path.of("../5eMap/entities/r.1.0.mca");
        assumeTrue(Files.isRegularFile(regionPath), "local 5eMap fixture is not available");

        MCARegion<MCAEntityChunk> region = new MCARegion<>(new MCAEntityChunkLoader(), regionPath);
        int frames = 0;
        for (Entity entity : region.loadChunk(45, 3).getEntities()) {
            if (!(entity instanceof ItemFrameEntity frame) || entity.getPos() == null) continue;
            if (entity.getPos().getX() < 727d || entity.getPos().getX() > 733d ||
                    entity.getPos().getY() < 2d || entity.getPos().getY() > 4d ||
                    Math.abs(entity.getPos().getZ() - 57.96875d) > 0.001d) continue;
            assertTrue(frame.isInvisible());
            frames++;
        }
        assertEquals(12, frames);
    }

    private static MCAEntity[] entities(int count) {
        MCAEntity[] result = new MCAEntity[count];
        for (int i = 0; i < count; i++) result[i] = new MCAEntity();
        return result;
    }

    private static void setPassengers(MCAEntity entity, Entity[] passengers) throws Exception {
        Field field = MCAEntity.class.getDeclaredField("passengers");
        field.setAccessible(true);
        field.set(entity, passengers);
    }
}
