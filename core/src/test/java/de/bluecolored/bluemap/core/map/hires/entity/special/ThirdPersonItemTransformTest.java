package de.bluecolored.bluemap.core.map.hires.entity.special;

import de.bluecolored.bluemap.core.map.hires.*;
import de.bluecolored.bluemap.core.resources.adapter.ResourcesGson;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ThirdPersonItemTransformTest {
    @Test void definitionContextSelectsLegacyDisplayTransformAndMirrorsLeftHand() throws Exception {
        Model source = ResourcesGson.INSTANCE.fromJson("""
                {"display":{"thirdperson_righthand":{"scale":[0.5,0.5,0.5],"translation":[2,3,4]}}}
                """, Model.class);
        var positions = ArrayTileModel.class.getDeclaredField("position");
        positions.setAccessible(true);
        for (boolean left : new boolean[]{false, true}) {
            ArrayTileModel tile = new ArrayTileModel(1);
            tile.add(1);
            tile.setPositions(0, .5f,.5f,.5f, 1.5f,.5f,.5f, .5f,1.5f,.5f);
            StaticItemRenderer.applyDisplayTransform(source,
                    left ? "third_person_left_hand" : "third_person_right_hand", new TileModelView(tile).initialize(0));
            float[] p = (float[]) positions.get(tile);
            assertEquals(left ? .375f : .625f, p[0], 1e-6);
            assertEquals(.6875f,p[1],1e-6); assertEquals(.75f,p[2],1e-6);
            assertEquals(.5f,p[3]-p[0],1e-6);
        }
    }
}
