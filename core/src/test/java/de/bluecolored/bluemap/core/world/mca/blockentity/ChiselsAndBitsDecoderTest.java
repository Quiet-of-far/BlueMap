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
package de.bluecolored.bluemap.core.world.mca.blockentity;

import de.bluecolored.bluemap.core.world.BlockEntity;
import de.bluecolored.bluemap.core.world.mca.MCAUtil;
import net.jpountz.lz4.LZ4FrameOutputStream;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.BitSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChiselsAndBitsDecoderTest {

    @Test
    void decodesModern1211VersionedPayload() throws Exception {
        ChiselsAndBitsDecoder.Result result = ChiselsAndBitsDecoder.decode(
                Map.of("version", 0, "payload", compress(modernPayload())), false);

        assertTrue(result.isSuccess(), result.error());
        assertDecodedCells(result.data());
    }

    @Test
    void decodesLegacyCompressedNamedRootPayload() throws Exception {
        ChiselsAndBitsDecoder.Result result = ChiselsAndBitsDecoder.decode(
                Map.of("compressed", (byte) 1, "data", compress(legacyPayload())), false);

        assertTrue(result.isSuccess(), result.error());
        assertDecodedCells(result.data());
    }

    @Test
    void decodesLegacyUncompressedCompound() {
        long[] packed = packedCells();
        Map<String, Object> storage = Map.of(
                "palette", List.of(
                        Map.of("state", "{\"Name\":\"minecraft:air\"}"),
                        Map.of("state", "{\"Name\":\"minecraft:stone\"}"),
                        Map.of("state", "{\"Name\":\"minecraft:oak_log\",\"Properties\":{\"axis\":\"x\"}}")
                ),
                "data", packed
        );

        ChiselsAndBitsDecoder.Result result = ChiselsAndBitsDecoder.decode(
                Map.of("compressed", (byte) 0, "data", Map.of("chiseledData", storage)), false);

        assertTrue(result.isSuccess(), result.error());
        assertDecodedCells(result.data());
    }

    @Test
    void rejectsUnknownModernStorageVersion() {
        ChiselsAndBitsDecoder.Result result = ChiselsAndBitsDecoder.decode(
                Map.of("version", 99, "payload", new byte[]{1}), false);

        assertFalse(result.isSuccess());
        assertTrue(result.error().contains("Unsupported"));
    }

    @Test
    void resolvesAndDecodesModernBlockEntityThroughMcaNbtPipeline() throws Exception {
        byte[] blockEntityNbt = nbt(true, out -> {
            string(out, "id", "chiselsandbits:chiseled_block");
            integer(out, "x", 12);
            integer(out, "y", 34);
            integer(out, "z", 56);
            compound(out, "data", data -> {
                integer(data, "version", 0);
                byteArray(data, "payload", compress(modernPayload()));
            });
        });

        BlockEntity blockEntity = MCAUtil.BLUENBT.read(new ByteArrayInputStream(blockEntityNbt), BlockEntity.class);
        assertTrue(blockEntity instanceof ChiseledBlockEntity);
        ChiseledBlockData data = ((ChiseledBlockEntity) blockEntity).getChiseledData().orElseThrow();
        assertDecodedCells(data);
        assertEquals(12, blockEntity.getX());
        assertEquals(34, blockEntity.getY());
        assertEquals(56, blockEntity.getZ());
    }

    private static void assertDecodedCells(ChiseledBlockData data) {
        assertEquals("minecraft:stone", data.get(0, 0, 0).blockState().getId().getFormatted());
        assertEquals("minecraft:oak_log", data.get(15, 15, 15).blockState().getId().getFormatted());
        assertEquals("x", data.get(15, 15, 15).blockState().getProperties().get("axis"));
        assertTrue(data.get(7, 8, 9).isAir());
    }

    /** NbtIo.writeAnyTag-compatible (unnamed root) payload used by C&B 1.21.1. */
    private static byte[] modernPayload() throws IOException {
        return nbt(false, out -> {
            compound(out, "storage", storage -> {
                compound(storage, "palette", palette -> {
                    listOfCompounds(palette, "entries", List.of(
                            entry("minecraft:air", null),
                            entry("minecraft:stone", null),
                            entry("minecraft:oak_log", Map.of("axis", "x"))
                    ));
                });
                longArray(storage, "data", packedCells());
            });
        });
    }

    /** NbtIo.write-compatible (named root) payload used by older C&B releases. */
    private static byte[] legacyPayload() throws IOException {
        return nbt(true, out -> {
            compound(out, "chiseledData", storage -> {
                listOfCompounds(storage, "palette", List.of(
                        legacyEntry("{\"Name\":\"minecraft:air\"}"),
                        legacyEntry("{\"Name\":\"minecraft:stone\"}"),
                        legacyEntry("{\"Name\":\"minecraft:oak_log\",\"Properties\":{\"axis\":\"x\"}}")
                ));
                byteArray(storage, "data", packedBits().toByteArray());
            });
        });
    }

    private static CompoundWriter entry(String id, Map<String, String> properties) {
        return out -> compound(out, "state", information -> {
            compound(information, "state", state -> {
                string(state, "Name", id);
                if (properties != null) {
                    compound(state, "Properties", values -> {
                        for (Map.Entry<String, String> property : properties.entrySet())
                            string(values, property.getKey(), property.getValue());
                    });
                }
            });
        });
    }

    private static CompoundWriter legacyEntry(String state) {
        return out -> string(out, "state", state);
    }

    private static long[] packedCells() {
        return packedBits().toLongArray();
    }

    private static BitSet packedBits() {
        BitSet bits = new BitSet(ChiseledBlockData.ENTRY_COUNT * 2);
        set(bits, ChiseledBlockData.index(0, 0, 0), 1);
        set(bits, ChiseledBlockData.index(15, 15, 15), 2);
        return bits;
    }

    private static void set(BitSet bits, int entry, int value) {
        int offset = entry * 2;
        if ((value & 1) != 0) bits.set(offset);
        if ((value & 2) != 0) bits.set(offset + 1);
    }

    private static byte[] compress(byte[] payload) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (LZ4FrameOutputStream lz4 = new LZ4FrameOutputStream(bytes)) {
            lz4.write(payload);
        }
        return bytes.toByteArray();
    }

    private static byte[] nbt(boolean namedRoot, CompoundWriter root) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(10);
            if (namedRoot) out.writeUTF("");
            root.write(out);
            out.writeByte(0);
        }
        return bytes.toByteArray();
    }

    private static void compound(DataOutputStream out, String name, CompoundWriter writer) throws IOException {
        out.writeByte(10);
        out.writeUTF(name);
        writer.write(out);
        out.writeByte(0);
    }

    private static void listOfCompounds(DataOutputStream out, String name, List<CompoundWriter> entries) throws IOException {
        out.writeByte(9);
        out.writeUTF(name);
        out.writeByte(10);
        out.writeInt(entries.size());
        for (CompoundWriter entry : entries) {
            entry.write(out);
            out.writeByte(0);
        }
    }

    private static void string(DataOutputStream out, String name, String value) throws IOException {
        out.writeByte(8);
        out.writeUTF(name);
        out.writeUTF(value);
    }

    private static void integer(DataOutputStream out, String name, int value) throws IOException {
        out.writeByte(3);
        out.writeUTF(name);
        out.writeInt(value);
    }

    private static void byteArray(DataOutputStream out, String name, byte[] values) throws IOException {
        out.writeByte(7);
        out.writeUTF(name);
        out.writeInt(values.length);
        out.write(values);
    }

    private static void longArray(DataOutputStream out, String name, long[] values) throws IOException {
        out.writeByte(12);
        out.writeUTF(name);
        out.writeInt(values.length);
        for (long value : values) out.writeLong(value);
    }

    @FunctionalInterface
    private interface CompoundWriter {
        void write(DataOutputStream out) throws IOException;
    }
}
