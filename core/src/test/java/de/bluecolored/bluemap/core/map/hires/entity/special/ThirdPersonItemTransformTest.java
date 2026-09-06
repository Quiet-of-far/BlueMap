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
