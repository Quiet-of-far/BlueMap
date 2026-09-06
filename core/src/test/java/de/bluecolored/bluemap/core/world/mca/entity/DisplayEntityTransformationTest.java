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

import de.bluecolored.bluemap.core.util.math.MatrixM4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DisplayEntityTransformationTest {

    @Test
    void keepsTranslationIndependentFromRotationAndScale() {
        DisplayEntity display = new DisplayEntity();
        display.transformation.translation = new float[]{1f, 2f, 3f};
        display.transformation.scale = new float[]{2f, 3f, 4f};
        float halfSqrtTwo = (float) Math.sqrt(0.5);
        display.transformation.leftRotation = new float[]{0f, 0f, halfSqrtTwo, halfSqrtTwo};

        MatrixM4f matrix = display.createTransformationMatrix();

        assertEquals(1f, matrix.m03, 0.00001f);
        assertEquals(2f, matrix.m13, 0.00001f);
        assertEquals(3f, matrix.m23, 0.00001f);

        // The local point (1, 0, 0) is first scaled to (2, 0, 0),
        // then rotated to (0, 2, 0), and finally translated.
        assertEquals(1f, matrix.m00 + matrix.m03, 0.00001f);
        assertEquals(4f, matrix.m10 + matrix.m13, 0.00001f);
        assertEquals(3f, matrix.m20 + matrix.m23, 0.00001f);
    }
}
