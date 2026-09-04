/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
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
