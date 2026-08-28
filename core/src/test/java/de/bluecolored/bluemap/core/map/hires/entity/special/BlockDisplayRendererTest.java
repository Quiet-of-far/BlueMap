/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.map.hires.entity.special;

import de.bluecolored.bluemap.core.map.hires.ArrayTileModel;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.world.mca.entity.BlockDisplayEntity;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockDisplayRendererTest {

    @Test
    void mirrorsWindingOnceWithoutDuplicatingGeometry() throws Exception {
        ArrayTileModel model = new ArrayTileModel(1);
        int face = model.add(1);
        model.setPositions(face, 0,0,0, 1,0,0, 0,1,0)
                .setUvs(face, 0,0, 1,0, 0,1)
                .setAOs(face, .1f,.2f,.3f)
                .setColor(face, .4f,.5f,.6f)
                .setSunlight(face, 7)
                .setBlocklight(face, 8)
                .setMaterialIndex(face, 9);

        BlockDisplayEntity display = new BlockDisplayEntity();
        display.getTransformation().getScale()[0] = -1f;
        assertTrue(display.hasMirroredTransformation());
        BlockDisplayRenderer.applyDisplayTransformation(display,
                new TileModelView(model).initialize(0), 0);

        assertEquals(1, model.size());
        float[] positions = floats(model, "position");
        assertArrayEquals(new float[]{0,1,0, -1,0,0, 0,0,0}, slice(positions, 0, 9));
        assertArrayEquals(new float[]{.3f,.2f,.1f}, slice(floats(model, "ao"), 0, 3));
        assertEquals(9, ints(model, "materialIndex")[0]);
    }

    private static float[] floats(ArrayTileModel model, String name) throws Exception {
        Field field = ArrayTileModel.class.getDeclaredField(name);
        field.setAccessible(true);
        return (float[]) field.get(model);
    }

    private static int[] ints(ArrayTileModel model, String name) throws Exception {
        Field field = ArrayTileModel.class.getDeclaredField(name);
        field.setAccessible(true);
        return (int[]) field.get(model);
    }

    private static float[] slice(float[] values, int from, int to) {
        return java.util.Arrays.copyOfRange(values, from, to);
    }
}
