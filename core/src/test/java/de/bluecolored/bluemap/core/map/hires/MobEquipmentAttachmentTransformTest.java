/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.core.map.hires;

import de.bluecolored.bluemap.core.map.hires.entity.special.MobEquipmentRenderer;
import de.bluecolored.bluemap.core.resources.adapter.ResourcesGson;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.entities.model.EntitySkeleton;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MobEquipmentAttachmentTransformTest {
    @Test void itemBasisIncludesTheReflectionNotJustCorrectCenter() {
        Model source = ResourcesGson.INSTANCE.fromJson("""
                {"elements":[{"name":"right_arm","parent":"root","from":[-3,-10,-2],"to":[1,2,2],
                "transform":[1,0,0,-5,0,1,0,22,0,0,1,0,0,0,0,1],"faces":{}}]}
                """, Model.class);
        ArrayTileModel geometry = new ArrayTileModel(1);
        geometry.add(1);
        geometry.setPositions(0,.5f,.5f,.5f, .5f,1.5f,.5f, .5f,.5f,1.5f);
        MobEquipmentRenderer.applyHandAttachment(new TileModelView(geometry).initialize(0),
                EntitySkeleton.fromModel(source).bone("right_arm"), true);
        // invertOrientation swaps vertices 0 and 2: original +Y points to -Z,
        // original +Z points up. Both were missed by the old center-only test.
        assertEquals(1f,geometry.position[1]-geometry.position[7],1e-5);
        assertEquals(-1f,geometry.position[5]-geometry.position[8],1e-5);
    }
    @Test
    void conjugatesVanillaHandTransformIntoBlueMapCoordinates() {
        Model source = ResourcesGson.INSTANCE.fromJson("""
                {"elements":[{"name":"right_arm","parent":"root","from":[-3,-10,-2],"to":[1,2,2],
                "transform":[1,0,0,-5,0,1,0,22,0,0,1,0,0,0,0,1],"faces":{}}]}
                """, Model.class);
        EntitySkeleton.Bone hand = EntitySkeleton.fromModel(source).bone("right_arm");
        ArrayTileModel geometry = new ArrayTileModel(1);
        geometry.add(1);
        // The centre of an already display-transformed item model.
        geometry.setPositions(0, .5f, .5f, .5f, .5f, .5f, .5f, .5f, .5f, .5f);

        MobEquipmentRenderer.applyHandAttachment(new TileModelView(geometry).initialize(0), hand, true);

        assertEquals(-.375f, geometry.position[0], .0001f);
        assertEquals(.75f, geometry.position[1], .0001f);
        assertEquals(-.125f, geometry.position[2], .0001f);
    }
}
