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
package de.bluecolored.bluemap.entities.model;

import de.bluecolored.bluemap.core.resources.adapter.ResourcesGson;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class EntitySkeletonTest {
    @Test
    void preservesNamedBoneTransformAndCombinesCuboidBounds() {
        Model model = ResourcesGson.INSTANCE.fromJson("""
                {"elements":[
                  {"name":"right_arm","parent":"body","from":[-3,-10,-2],"to":[1,2,2],
                   "transform":[1,0,0,-5,0,1,0,22,0,0,1,0,0,0,0,1],"faces":{}},
                  {"name":"right_arm","parent":"body","from":[-4,-12,-1],"to":[0,-10,1],
                   "transform":[1,0,0,-5,0,1,0,22,0,0,1,0,0,0,0,1],"faces":{}}
                ]}
                """, Model.class);
        EntitySkeleton.Bone arm = EntitySkeleton.fromModel(model).bone("right_arm");
        assertNotNull(arm);
        assertEquals(-12f, arm.min().getY());
        assertEquals(2f, arm.max().getY());
        assertEquals(-5f / 16f, arm.blockTransform().m03, 0.0001f);
        assertEquals(22f / 16f, arm.blockTransform().m13, 0.0001f);
    }
}
