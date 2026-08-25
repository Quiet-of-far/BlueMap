/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires;

import de.bluecolored.bluemap.core.map.hires.entity.special.SpecialEntityRenderUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class BoxWindingTest {

    @Test
    void allBoxTriangleNormalsPointOutwards() {
        ArrayTileModel model = new ArrayTileModel(12);
        SpecialEntityRenderUtil.addBox(new TileModelView(model), 0,
                -1f, -1f, -1f, 1f, 1f, 1f, 15, 15);

        for (int face = 0; face < model.size(); face++) {
            int offset = face * ArrayTileModel.FI_POSITION;
            float ax = model.position[offset], ay = model.position[offset + 1], az = model.position[offset + 2];
            float bx = model.position[offset + 3], by = model.position[offset + 4], bz = model.position[offset + 5];
            float cx = model.position[offset + 6], cy = model.position[offset + 7], cz = model.position[offset + 8];
            float nx = (by - ay) * (cz - az) - (bz - az) * (cy - ay);
            float ny = (bz - az) * (cx - ax) - (bx - ax) * (cz - az);
            float nz = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
            float centerX = (ax + bx + cx) / 3f;
            float centerY = (ay + by + cy) / 3f;
            float centerZ = (az + bz + cz) / 3f;
            assertTrue(nx * centerX + ny * centerY + nz * centerZ > 0f, "face=" + face);
        }
    }
}
