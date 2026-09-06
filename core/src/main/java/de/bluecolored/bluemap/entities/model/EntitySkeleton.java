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
package de.bluecolored.bluemap.entities.model;

import com.flowpowered.math.vector.Vector3f;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Element;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.util.math.MatrixM4f;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Runtime view of the named ModelPart hierarchy retained in generated entity models.
 * Cuboids sharing a name use one bone transform; empty bones can be supplied by the
 * source-derived catalog without inventing geometry.
 */
public final class EntitySkeleton {
    private final Map<String, Bone> bones;

    private EntitySkeleton(Map<String, Bone> bones) {
        this.bones = bones;
    }

    public static EntitySkeleton fromModel(Model model) {
        Map<String, Bone> result = new LinkedHashMap<>();
        if (model != null && model.getElements() != null) {
            for (Element element : model.getElements()) {
                if (element == null || element.getName() == null || element.getName().isBlank()) continue;
                result.compute(element.getName(), (name, current) -> current == null
                        ? new Bone(name, element.getParent(), new MatrixM4f().copy(element.getTransformMatrix()),
                        element.getFrom(), element.getTo())
                        : current.include(element.getFrom(), element.getTo()));
            }
        }
        return new EntitySkeleton(Map.copyOf(result));
    }

    public @Nullable Bone bone(String name) {
        return bones.get(name);
    }

    public Map<String, Bone> bones() {
        return bones;
    }

    public record Bone(String name, String parent, MatrixM4f transform, Vector3f min, Vector3f max) {
        private Bone include(Vector3f from, Vector3f to) {
            return new Bone(name, parent, transform,
                    new Vector3f(Math.min(min.getX(), from.getX()), Math.min(min.getY(), from.getY()), Math.min(min.getZ(), from.getZ())),
                    new Vector3f(Math.max(max.getX(), to.getX()), Math.max(max.getY(), to.getY()), Math.max(max.getZ(), to.getZ())));
        }

        /** Converts the baked pixel-space ModelPart transform to BlueMap block units. */
        public MatrixM4f blockTransform() {
            MatrixM4f source = transform;
            return new MatrixM4f().set(
                    source.m00, source.m01, source.m02, source.m03 / 16f,
                    source.m10, source.m11, source.m12, source.m13 / 16f,
                    source.m20, source.m21, source.m22, source.m23 / 16f,
                    source.m30, source.m31, source.m32, source.m33
            );
        }
    }
}
