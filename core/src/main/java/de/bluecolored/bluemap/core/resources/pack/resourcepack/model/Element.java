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
package de.bluecolored.bluemap.core.resources.pack.resourcepack.model;

import com.flowpowered.math.vector.Vector3f;
import com.flowpowered.math.vector.Vector4f;
import com.google.gson.Gson;
import com.google.gson.annotations.JsonAdapter;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.adapter.AbstractTypeAdapterFactory;
import de.bluecolored.bluemap.core.resources.adapter.PostDeserialize;
import de.bluecolored.bluemap.core.resources.pack.ResourcePool;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.Texture;
import de.bluecolored.bluemap.core.util.Direction;
import de.bluecolored.bluemap.core.util.math.MatrixM4f;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.IOException;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

@SuppressWarnings({"FieldMayBeFinal", "FieldCanBeLocal", "unused"})
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public class Element {
    private static final Vector3f FULL_BLOCK_MIN = Vector3f.ZERO;
    private static final Vector3f FULL_BLOCK_MAX = new Vector3f(16, 16, 16);

    private Vector3f from = FULL_BLOCK_MIN, to = FULL_BLOCK_MAX;
    private Rotation rotation = Rotation.ZERO;
    /** Optional baked entity-part transform, stored row-major. */
    private float[] transform;
    /** Entity-model metadata retained for state-dependent part visibility. */
    private String name = "", parent = "", visibilityGroup = "";
    private Vector3f pivot = Vector3f.ZERO, partRotation = Vector3f.ZERO;
    /** Original ModelPart cube metadata retained for version/state audits. */
    private Vector3f deformation = Vector3f.ZERO;
    private boolean mirror;
    private boolean shade = true;
    private int lightEmission = 0;
    private EnumMap<Direction, Face> faces = new EnumMap<>(Direction.class);

    private transient MatrixM4f transformMatrix;

    public Element(Vector3f from, Vector3f to, Map<Direction, Face> faces) {
        this.from = from;
        this.to = to;
        this.faces.putAll(faces);
        init();
    }

    public Element(Vector3f from, Vector3f to, Rotation rotation, Map<Direction, Face> faces) {
        this.from = from;
        this.to = to;
        this.rotation = rotation;
        this.faces.putAll(faces);
        init();
    }

    public Element(Vector3f from, Vector3f to, Rotation rotation, boolean shade, int lightEmission, Map<Direction, Face> faces) {
        this.from = from;
        this.to = to;
        this.rotation = rotation;
        this.shade = shade;
        this.lightEmission = lightEmission;
        this.faces.putAll(faces);
        init();
    }

    private Element(Element copyFrom) {
        this.from = copyFrom.from;
        this.to = copyFrom.to;
        this.rotation = copyFrom.rotation;
        this.transform = copyFrom.transform == null ? null : Arrays.copyOf(copyFrom.transform, copyFrom.transform.length);
        this.name = copyFrom.name;
        this.parent = copyFrom.parent;
        this.visibilityGroup = copyFrom.visibilityGroup;
        this.pivot = copyFrom.pivot;
        this.partRotation = copyFrom.partRotation;
        this.deformation = copyFrom.deformation;
        this.mirror = copyFrom.mirror;
        this.shade = copyFrom.shade;
        this.lightEmission = copyFrom.lightEmission;

        copyFrom.faces.forEach((direction, face) -> this.faces.put(direction, face.copy()));
        init();
    }

    @PostDeserialize
    private void init() {
        faces.forEach((direction, face) -> face.init(direction, this::calculateDefaultUV));
        if (transform != null && transform.length == 16) {
            transformMatrix = new MatrixM4f().set(
                    transform[0], transform[1], transform[2], transform[3],
                    transform[4], transform[5], transform[6], transform[7],
                    transform[8], transform[9], transform[10], transform[11],
                    transform[12], transform[13], transform[14], transform[15]
            );
        } else {
            transformMatrix = rotation.getMatrix();
        }
    }

    private Vector4f calculateDefaultUV(Direction face) {
        return switch (face) {
            case UP -> new Vector4f(
                    from.getX(), from.getZ(),
                    to.getX(), to.getZ()
            );
            case DOWN -> new Vector4f(
                    from.getX(), 16 - to.getZ(),
                    to.getX(), 16 - from.getZ()
            );
            case NORTH -> new Vector4f(
                    16 - to.getX(), 16 - to.getY(),
                    16 - from.getX(), 16 - from.getY()
            );
            case SOUTH -> new Vector4f(
                    from.getX(), 16 - to.getY(),
                    to.getX(), 16 - from.getY()
            );
            case EAST -> new Vector4f(
                    16 - to.getZ(), 16 - to.getY(),
                    16 - from.getZ(), 16 - from.getY()
            );
            case WEST -> new Vector4f(
                    from.getZ(), 16 - to.getY(),
                    to.getZ(), 16 - from.getY()
            );
        };
    }

    public Element copy() {
        return new Element(this);
    }

    /**
     * Resource inheritance and renderer-side filtering both copy elements.
     * Keep this accessor defensive so older cached/deserialized resources that
     * predate the baked transform field can never expose a null matrix.
     */
    public MatrixM4f getTransformMatrix() {
        if (transformMatrix == null) init();
        return transformMatrix;
    }

    boolean isFullCube() {
        if (!(FULL_BLOCK_MIN.equals(from) && FULL_BLOCK_MAX.equals(to))) return false;
        for (Direction dir : Direction.values()) {
            if (!faces.containsKey(dir)) return false;
        }
        return true;
    }

    public void optimize(ResourcePool<Texture> texturePool) {
        for (var face : faces.values())  {
            face.optimize(texturePool);
        }
    }

}
