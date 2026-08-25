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

import com.flowpowered.math.vector.Vector2i;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.mca.entity.MCAEntity;
import de.bluecolored.bluenbt.NBTName;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public class MCAEntityChunk {

    private static final Entity[] EMPTY_ENTITIES = new Entity[0];
    private static final int MAX_PASSENGER_DEPTH = 64;

    public static final MCAEntityChunk EMPTY_CHUNK = new MCAEntityChunk();
    public static final MCAEntityChunk ERRORED_CHUNK = new MCAEntityChunk();

    @NBTName("Entities")
    public Entity[] entities = EMPTY_ENTITIES;

    @NBTName("DataVersion")
    public int dataVersion = -1;

    @NBTName("Position")
    public Vector2i position = Vector2i.ZERO;

    private transient Entity[] flattenedRoots;
    private transient Entity[] flattenedEntities;

    public Entity[] getEntities() {
        if (entities.length == 0) return EMPTY_ENTITIES;
        if (flattenedRoots == entities && flattenedEntities != null) return flattenedEntities;

        List<Entity> flattened = new ArrayList<>(entities.length);
        Set<Entity> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Entity entity : entities)
            appendEntityTree(entity, 0, flattened, visited);
        flattenedRoots = entities;
        flattenedEntities = flattened.toArray(EMPTY_ENTITIES);
        return flattenedEntities;
    }

    private static void appendEntityTree(Entity entity, int depth, List<Entity> target, Set<Entity> visited) {
        if (entity == null || depth > MAX_PASSENGER_DEPTH || !visited.add(entity)) return;
        target.add(entity);
        if (!(entity instanceof MCAEntity mcaEntity)) return;
        for (Entity passenger : mcaEntity.getPassengers())
            appendEntityTree(passenger, depth + 1, target, visited);
    }

    public int getDataVersion() {
        return dataVersion;
    }

    public Vector2i getPosition() {
        return position;
    }

}
