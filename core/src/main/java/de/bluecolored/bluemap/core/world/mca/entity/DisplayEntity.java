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
package de.bluecolored.bluemap.core.world.mca.entity;

import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.util.math.MatrixM4f;
import lombok.Getter;

@Getter
@SuppressWarnings("FieldMayBeFinal")
public class DisplayEntity extends MCAEntity {

    Transformation transformation = new Transformation();
    String billboard = "fixed";
    Brightness brightness;
    int glowColorOverride = -1;

    public void applyTransformation(TileModelView model) {
        model.transform(createTransformationMatrix());
    }

    public boolean hasMirroredTransformation() {
        Transformation t = transformation == null ? new Transformation() : transformation;
        float[] scale = vector(t.scale, 1f, 1f, 1f);
        return scale[0] * scale[1] * scale[2] < -1e-7f;
    }

    MatrixM4f createTransformationMatrix() {
        Transformation t = transformation == null ? new Transformation() : transformation;
        float[] translation = vector(t.translation, 0f, 0f, 0f);
        float[] scale = vector(t.scale, 1f, 1f, 1f);
        float[] left = quaternion(t.leftRotation);
        float[] right = quaternion(t.rightRotation);

        // MatrixM4f composes new operations on the left. Minecraft's display
        // decomposition is T * left-rotation * scale * right-rotation, so the
        // operations have to be supplied in the opposite order here.
        return new MatrixM4f()
                .rotateByQuaternion(right[0], right[1], right[2], right[3])
                .scale(scale[0], scale[1], scale[2])
                .rotateByQuaternion(left[0], left[1], left[2], left[3])
                .translate(translation[0], translation[1], translation[2]);
    }

    public int blockLight(int fallback) {
        return brightness == null ? fallback : clampLight(brightness.block);
    }

    public int skyLight(int fallback) {
        return brightness == null ? fallback : clampLight(brightness.sky);
    }

    private static int clampLight(int light) {
        return Math.max(0, Math.min(15, light));
    }

    private static float[] vector(float[] value, float x, float y, float z) {
        return value != null && value.length >= 3 ? value : new float[]{x, y, z};
    }

    private static float[] quaternion(float[] value) {
        return value != null && value.length >= 4 ? value : new float[]{0f, 0f, 0f, 1f};
    }

    @Getter
    @SuppressWarnings("FieldMayBeFinal")
    public static class Transformation {
        float[] translation = {0f, 0f, 0f};
        float[] scale = {1f, 1f, 1f};
        float[] leftRotation = {0f, 0f, 0f, 1f};
        float[] rightRotation = {0f, 0f, 0f, 1f};
    }

    @Getter
    @SuppressWarnings("FieldMayBeFinal")
    public static class Brightness {
        int block;
        int sky;
    }
}
