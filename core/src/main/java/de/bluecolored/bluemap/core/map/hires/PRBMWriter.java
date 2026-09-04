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
package de.bluecolored.bluemap.core.map.hires;

import de.bluecolored.bluemap.core.util.math.VectorM3f;
import de.bluecolored.bluemap.core.util.stream.CountingOutputStream;

import java.io.Closeable;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SuppressWarnings("unused")
public class PRBMWriter implements Closeable {

    public static final int FORMAT_VERSION = 2;
    private static final int HEADER_BITS = 0b0_0_0_00111; // indexed _ indices-type _ endianness (little) _ attribute-nr (7)

    private static final int ATTRIBUTE_TYPE_FLOAT = 0;
    private static final int ATTRIBUTE_TYPE_INTEGER = 1 << 7;

    private static final int ATTRIBUTE_NOT_NORMALIZED = 0;
    private static final int ATTRIBUTE_NORMALIZED = 1 << 6;

    private static final int ATTRIBUTE_CARDINALITY_SCALAR = 0;
    private static final int ATTRIBUTE_CARDINALITY_2D_VEC = 1 << 4;
    private static final int ATTRIBUTE_CARDINALITY_3D_VEC = 2 << 4;
    private static final int ATTRIBUTE_CARDINALITY_4D_VEC = 3 << 4;

    private static final int ATTRIBUTE_ENCODING_SIGNED_32BIT_FLOAT = 1;
    private static final int ATTRIBUTE_ENCODING_SIGNED_8BIT_INT = 3;
    private static final int ATTRIBUTE_ENCODING_SIGNED_16BIT_INT = 4;
    private static final int ATTRIBUTE_ENCODING_SIGNED_32BIT_INT = 6;
    private static final int ATTRIBUTE_ENCODING_UNSIGNED_8BIT_INT = 7;
    private static final int ATTRIBUTE_ENCODING_UNSIGNED_16BIT_INT = 8;
    private static final int ATTRIBUTE_ENCODING_UNSIGNED_32BIT_INT = 10;

    private final CountingOutputStream out;

    public PRBMWriter(OutputStream out) {
        this.out = new CountingOutputStream(out);
    }

    public void write(ArrayTileModel model) throws IOException {
        IndexData indexData = buildIndex(model);
        int valueCount = indexData == null ? model.size * 3 : indexData.vertices.size();
        int indexCount = indexData == null ? 0 : indexData.indices.length;
        boolean wideIndices = indexData != null && valueCount > 0xFFFF;

        out.write(FORMAT_VERSION); // version - 1 byte
        out.write(HEADER_BITS | (indexData == null ? 0 : 0x80) | (wideIndices ? 0x40 : 0));
        write3byteValue(valueCount);
        write3byteValue(indexCount);

        writePositionArray(model, indexData);
        writeNormalArray(model, indexData);
        writeColorArray(model, indexData);
        writeUvArray(model, indexData);
        writeAoArray(model, indexData);
        writeBlocklightArray(model, indexData);
        writeSunlightArray(model, indexData);

        if (indexData != null) {
            writePadding();
            for (int index : indexData.indices) {
                if (wideIndices) write4byteValue(index);
                else write2byteValue(index);
            }
        }

        writeMaterialGroups(model);
    }

    @Override
    public void close() throws IOException {
        out.close();
    }

    private void writePositionArray(ArrayTileModel model, IndexData indexData) throws IOException {
        float[] position = model.position;

        writeString("position");
        out.write(
                ATTRIBUTE_TYPE_FLOAT |
                ATTRIBUTE_NOT_NORMALIZED |
                ATTRIBUTE_CARDINALITY_3D_VEC |
                ATTRIBUTE_ENCODING_SIGNED_32BIT_FLOAT
        );

        writePadding();

        if (indexData != null) {
            for (Vertex vertex : indexData.vertices) {
                writeFloat(Float.intBitsToFloat(vertex.px));
                writeFloat(Float.intBitsToFloat(vertex.py));
                writeFloat(Float.intBitsToFloat(vertex.pz));
            }
        } else {
            int posSize = model.size * ArrayTileModel.FI_POSITION;
            for (int i = 0; i < posSize; i++) writeFloat(position[i]);
        }
    }

    private void writeNormalArray(ArrayTileModel model, IndexData indexData) throws IOException {
        VectorM3f normal = new VectorM3f(0, 0, 0);
        float[] position = model.position;

        writeString("normal");
        out.write(
                ATTRIBUTE_TYPE_FLOAT |
                ATTRIBUTE_NORMALIZED |
                ATTRIBUTE_CARDINALITY_3D_VEC |
                ATTRIBUTE_ENCODING_SIGNED_8BIT_INT
        );

        writePadding();

        if (indexData != null) {
            for (Vertex vertex : indexData.vertices) {
                out.write(vertex.nx);
                out.write(vertex.ny);
                out.write(vertex.nz);
            }
            return;
        }

        int pi, i, j;
        for (i = 0; i < model.size; i++) {
            pi = i * ArrayTileModel.FI_POSITION;
            calculateSurfaceNormal(
                    position[pi], position[pi + 1], position[pi + 2],
                    position[pi + 3], position[pi + 4], position[pi + 5],
                    position[pi + 6], position[pi + 7], position[pi + 8],
                    normal
            );

            for (j = 0; j < 3; j++) { // all 3 points
                writeNormalizedSignedByteValue(normal.x);
                writeNormalizedSignedByteValue(normal.y);
                writeNormalizedSignedByteValue(normal.z);
            }
        }
    }

    private void writeColorArray(ArrayTileModel model, IndexData indexData) throws IOException {
        float[] color = model.color;

        writeString("color");
        out.write(
                ATTRIBUTE_TYPE_FLOAT |
                ATTRIBUTE_NORMALIZED |
                ATTRIBUTE_CARDINALITY_3D_VEC |
                ATTRIBUTE_ENCODING_UNSIGNED_8BIT_INT
        );

        writePadding();

        if (indexData != null) {
            for (Vertex vertex : indexData.vertices) {
                out.write(vertex.r);
                out.write(vertex.g);
                out.write(vertex.b);
            }
            return;
        }

        int colorSize = model.size * ArrayTileModel.FI_COLOR, i, j;
        for (i = 0; i < colorSize; i += 3) {
            for (j = 0; j < 3; j++) {
                writeNormalizedUnsignedByteValue(color[i]);
                writeNormalizedUnsignedByteValue(color[i + 1]);
                writeNormalizedUnsignedByteValue(color[i + 2]);
            }
        }
    }

    private void writeUvArray(ArrayTileModel model, IndexData indexData) throws IOException {
        float[] uv = model.uv;

        writeString("uv");
        out.write(
                ATTRIBUTE_TYPE_FLOAT |
                ATTRIBUTE_NOT_NORMALIZED |
                ATTRIBUTE_CARDINALITY_2D_VEC |
                ATTRIBUTE_ENCODING_SIGNED_32BIT_FLOAT
        );

        writePadding();

        if (indexData != null) {
            for (Vertex vertex : indexData.vertices) {
                writeFloat(Float.intBitsToFloat(vertex.u));
                writeFloat(Float.intBitsToFloat(vertex.v));
            }
        } else {
            int uvSize = model.size * ArrayTileModel.FI_UV;
            for (int i = 0; i < uvSize; i++) writeFloat(uv[i]);
        }
    }

    private void writeAoArray(ArrayTileModel model, IndexData indexData) throws IOException {
        float[] ao = model.ao;

        writeString("ao");
        out.write(
                ATTRIBUTE_TYPE_FLOAT |
                ATTRIBUTE_NORMALIZED |
                ATTRIBUTE_CARDINALITY_SCALAR |
                ATTRIBUTE_ENCODING_UNSIGNED_8BIT_INT
        );

        writePadding();

        if (indexData != null) {
            for (Vertex vertex : indexData.vertices) out.write(vertex.ao);
        } else {
            int uvSize = model.size * ArrayTileModel.FI_AO;
            for (int i = 0; i < uvSize; i++) writeNormalizedUnsignedByteValue(ao[i]);
        }
    }

    private void writeBlocklightArray(ArrayTileModel model, IndexData indexData) throws IOException {
        byte[] blocklight = model.blocklight;

        writeString("blocklight");
        out.write(
                ATTRIBUTE_TYPE_FLOAT |
                ATTRIBUTE_NOT_NORMALIZED |
                ATTRIBUTE_CARDINALITY_SCALAR |
                ATTRIBUTE_ENCODING_SIGNED_8BIT_INT
        );

        writePadding();

        if (indexData != null) {
            for (Vertex vertex : indexData.vertices) out.write(vertex.blocklight);
        } else {
            int blSize = model.size * ArrayTileModel.FI_BLOCKLIGHT;
            for (int i = 0; i < blSize; i++) {
                out.write(blocklight[i]);
                out.write(blocklight[i]);
                out.write(blocklight[i]);
            }
        }
    }

    private void writeSunlightArray(ArrayTileModel model, IndexData indexData) throws IOException {
        byte[] sunlight = model.sunlight;

        writeString("sunlight");
        out.write(
                ATTRIBUTE_TYPE_FLOAT |
                ATTRIBUTE_NOT_NORMALIZED |
                ATTRIBUTE_CARDINALITY_SCALAR |
                ATTRIBUTE_ENCODING_SIGNED_8BIT_INT
        );

        writePadding();

        if (indexData != null) {
            for (Vertex vertex : indexData.vertices) out.write(vertex.sunlight);
        } else {
            int slSize = model.size * ArrayTileModel.FI_SUNLIGHT;
            for (int i = 0; i < slSize; i++) {
                out.write(sunlight[i]);
                out.write(sunlight[i]);
                out.write(sunlight[i]);
            }
        }
    }

    private IndexData buildIndex(ArrayTileModel model) {
        int valueCount = model.size * 3;
        if (valueCount == 0) return null;

        Map<Vertex, Integer> unique = new HashMap<>();
        List<Vertex> vertices = new ArrayList<>();
        int[] indices = new int[valueCount];
        VectorM3f normal = new VectorM3f(0, 0, 0);

        for (int face = 0; face < model.size; face++) {
            int pi = face * ArrayTileModel.FI_POSITION;
            calculateSurfaceNormal(
                    model.position[pi], model.position[pi + 1], model.position[pi + 2],
                    model.position[pi + 3], model.position[pi + 4], model.position[pi + 5],
                    model.position[pi + 6], model.position[pi + 7], model.position[pi + 8],
                    normal
            );
            int ci = face * ArrayTileModel.FI_COLOR;
            int ui = face * ArrayTileModel.FI_UV;
            int ai = face * ArrayTileModel.FI_AO;
            int colorR = normalizedUnsignedByte(model.color[ci]);
            int colorG = normalizedUnsignedByte(model.color[ci + 1]);
            int colorB = normalizedUnsignedByte(model.color[ci + 2]);
            int normalX = normalizedSignedByte(normal.x);
            int normalY = normalizedSignedByte(normal.y);
            int normalZ = normalizedSignedByte(normal.z);

            for (int point = 0; point < 3; point++) {
                int positionOffset = pi + point * 3;
                int uvOffset = ui + point * 2;
                Vertex vertex = new Vertex(
                        Float.floatToIntBits(model.position[positionOffset]),
                        Float.floatToIntBits(model.position[positionOffset + 1]),
                        Float.floatToIntBits(model.position[positionOffset + 2]),
                        normalX, normalY, normalZ,
                        colorR, colorG, colorB,
                        Float.floatToIntBits(model.uv[uvOffset]),
                        Float.floatToIntBits(model.uv[uvOffset + 1]),
                        normalizedUnsignedByte(model.ao[ai + point]),
                        model.blocklight[face] & 0xFF,
                        model.sunlight[face] & 0xFF
                );
                Integer index = unique.get(vertex);
                if (index == null) {
                    index = vertices.size();
                    unique.put(vertex, index);
                    vertices.add(vertex);
                }
                indices[face * 3 + point] = index;
            }
        }

        int indexBytes = vertices.size() > 0xFFFF ? 4 : 2;
        int bytesPerVertex = 29;
        if ((long) vertices.size() * bytesPerVertex + (long) indices.length * indexBytes >= (long) valueCount * bytesPerVertex)
            return null;
        return new IndexData(vertices, indices);
    }

    private static int normalizedSignedByte(float value) {
        return (byte) (value * 0x80 - 0.5) & 0xFF;
    }

    private static int normalizedUnsignedByte(float value) {
        return (int) (value * 0xFF) & 0xFF;
    }

    private record IndexData(List<Vertex> vertices, int[] indices) {}

    private record Vertex(int px, int py, int pz, int nx, int ny, int nz,
                          int r, int g, int b, int u, int v, int ao,
                          int blocklight, int sunlight) {}

    private void writeMaterialGroups(ArrayTileModel model) throws IOException {

        writePadding();

        if (model.size > 0) {
            int[] materialIndex = model.materialIndex;

            int     miSize = model.size * ArrayTileModel.FI_MATERIAL_INDEX,
                    lastMaterial = materialIndex[0],
                    material = lastMaterial, groupStart = 0;

            write4byteValue(RenderMaterial.textureIndex(material));
            write4byteValue(RenderMaterial.flags(material));
            write4byteValue(0);

            for (int i = 1; i < miSize; i++) {
                material = materialIndex[i];

                if (material != lastMaterial) {
                    write4byteValue((i - groupStart) * 3);

                    groupStart = i;

                    write4byteValue(RenderMaterial.textureIndex(material));
                    write4byteValue(RenderMaterial.flags(material));
                    write4byteValue(groupStart * 3);
                }

                lastMaterial = material;
            }

            write4byteValue((miSize - groupStart) * 3);

        }

        write4byteValue(-1);

    }

    private void writePadding() throws IOException {
        int paddingBytes = (int) (-out.getCount() & 0x3);
        for (int i = 0; i < paddingBytes; i++) {
            out.write(0);
        }
    }

    private void write2byteValue(int value) throws IOException {
        if (value > 0xFFFF) throw new IOException("Value too high: " + value);
        out.write(value & 0xFF);
        out.write((value >> 8) & 0xFF);
    }

    private void write3byteValue(int value) throws IOException {
        if (value > 0xFFFFFF) throw new IOException("Value too high: " + value);
        out.write(value & 0xFF);
        out.write((value >> 8) & 0xFF);
        out.write((value >> 16) & 0xFF);
    }

    private void write4byteValue(int value) throws IOException {
        out.write(value & 0xFF);
        out.write((value >> 8) & 0xFF);
        out.write((value >> 16) & 0xFF);
        out.write((value >> 24) & 0xFF);
    }

    private void writeFloat(float value) throws IOException {
        write4byteValue(Float.floatToIntBits(value));
    }

    private void writeNormalizedSignedByteValue(float value) throws IOException {
        byte normalized = (byte) (value * 0x80 - 0.5);
        out.write(normalized & 0xFF);
    }

    private void writeNormalizedUnsignedByteValue(float value) throws IOException {
        int normalized = (int) (value * 0xFF);
        out.write(normalized & 0xFF);
    }

    private void writeString(String value) throws IOException {
        out.write(value.getBytes(StandardCharsets.US_ASCII));
        out.write(0);
    }

    private void calculateSurfaceNormal(
            float p1x, float p1y, float p1z,
            float p2x, float p2y, float p2z,
            float p3x, float p3y, float p3z,
            VectorM3f target
    ){
        p2x -= p1x; p2y -= p1y; p2z -= p1z;
        p3x -= p1x; p3y -= p1y; p3z -= p1z;

        p1x = p2y * p3z - p2z * p3y;
        p1y = p2z * p3x - p2x * p3z;
        p1z = p2x * p3y - p2y * p3x;

        float length = (float) Math.sqrt(p1x * p1x + p1y * p1y + p1z * p1z);
        if (length < 1e-12f || !Float.isFinite(length)) {
            target.set(0f, 1f, 0f);
            return;
        }
        p1x /= length;
        p1y /= length;
        p1z /= length;

        target.set(p1x, p1y, p1z);
    }

}
