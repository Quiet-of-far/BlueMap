/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires.entity.special;

import de.bluecolored.bluemap.core.map.hires.ArrayTileModel;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.resources.adapter.ResourcesGson;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class StaticItemRendererTest {

    @Test
    void appliesDisplayTransformsAroundTheModelCenter() throws Exception {
        Model model = ResourcesGson.INSTANCE.fromJson("""
                {
                  "display": {
                    "fixed": {
                      "scale": [0.5, 0.25, 0.75],
                      "translation": [1, 2, 3]
                    }
                  }
                }
                """, Model.class);
        ArrayTileModel tileModel = new ArrayTileModel(1);
        TileModelView view = new TileModelView(tileModel);
        view.add(1);
        tileModel.setPositions(0,
                0f, 0f, 0f,
                1f, 0f, 0f,
                0f, 1f, 1f);

        StaticItemRenderer.applyDisplayTransform(model, "fixed", view);

        assertArrayEquals(new float[]{
                        0.3125f, 0.5f, 0.3125f,
                        0.8125f, 0.5f, 0.3125f,
                        0.3125f, 0.75f, 1.0625f
                }, positions(tileModel), 0.0001f);
    }

    private static float[] positions(ArrayTileModel model) throws Exception {
        Field field = ArrayTileModel.class.getDeclaredField("position");
        field.setAccessible(true);
        return (float[]) field.get(model);
    }
}
