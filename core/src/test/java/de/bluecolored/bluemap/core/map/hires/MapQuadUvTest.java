/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires;

import de.bluecolored.bluemap.core.map.hires.entity.special.SpecialEntityRenderUtil;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MapQuadUvTest {

    @Test
    void reversesOnlyTheHorizontalMapTextureAxis() {
        ArrayTileModel model = new ArrayTileModel(4);
        TileModelView view = new TileModelView(model);

        SpecialEntityRenderUtil.addDoubleSidedQuadMirroredU(
                view, 0, -0.5f, -0.5f, 0.5f, 0.5f, 0f, 15, 15
        );

        assertEquals(4, model.size());
        assertArrayEquals(new float[]{1f, 1f, 0f, 1f, 0f, 0f},
                Arrays.copyOf(model.uv, 6), 0f);
    }
}
