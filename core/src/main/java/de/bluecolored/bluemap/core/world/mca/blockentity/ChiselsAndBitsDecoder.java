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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.BlockState;
import de.bluecolored.bluenbt.BlueNBT;
import de.bluecolored.bluenbt.TypeToken;
import net.jpountz.lz4.LZ4FrameInputStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads the on-disk formats used by supported Chisels & Bits releases. */
final class ChiselsAndBitsDecoder {

    static final int MAX_COMPRESSED_BYTES = 4 * 1024 * 1024;
    static final int MAX_UNCOMPRESSED_BYTES = 16 * 1024 * 1024;
    static final int MAX_PALETTE_SIZE = ChiseledBlockData.ENTRY_COUNT;

    private static final BlueNBT NBT = new BlueNBT();
    private static final TypeToken<Object> OBJECT = TypeToken.of(Object.class);

    private ChiselsAndBitsDecoder() {}

    static Result decode(Object data, boolean compressed) {
        try {
            Object payloadRoot;
            if (data instanceof Map<?, ?> modern) {
                Object compressedFlag = modern.get("compressed");
                if (compressedFlag instanceof Number number) {
                    Object legacyData = modern.get("data");
                    if (number.byteValue() != 0) {
                        if (!(legacyData instanceof byte[] bytes))
                            throw new IOException("Missing compressed Chisels & Bits payload");
                        payloadRoot = decompress(bytes);
                    } else if (legacyData instanceof Map<?, ?>) {
                        payloadRoot = legacyData;
                    } else {
                        throw new IOException("Missing uncompressed Chisels & Bits payload");
                    }
                } else {
                    Number version = number(modern.get("version"));
                    if (version != null && version.intValue() != 0)
                        throw new IOException("Unsupported Chisels & Bits storage version: " + version);

                    Object payload = modern.get("payload");
                    if (payload instanceof byte[] bytes) {
                        payloadRoot = decompress(bytes);
                    } else if (looksLikeStorageRoot(modern)) {
                        payloadRoot = modern;
                    } else {
                        byte[] legacyPayload = findCompressedPayload(modern, 0);
                        if (legacyPayload == null)
                            throw new IOException("Missing Chisels & Bits payload");
                        payloadRoot = decompress(legacyPayload);
                    }
                }
            } else if (data instanceof byte[] bytes) {
                payloadRoot = compressed ? decompress(bytes) : readNbt(bytes);
            } else {
                throw new IOException("Missing Chisels & Bits block data");
            }

            if (!(payloadRoot instanceof Map<?, ?> root))
                throw new IOException("Chisels & Bits payload is not a compound");

            Object storageObject = root.get("storage");
            if (storageObject == null) storageObject = root.get("chiseledData");
            if (!(storageObject instanceof Map<?, ?> storage))
                throw new IOException("Missing Chisels & Bits state storage");

            return new Result(parseStorage(storage), null);
        } catch (Exception exception) {
            String message = exception.getMessage();
            if (message == null || message.isBlank()) message = exception.getClass().getSimpleName();
            return new Result(null, message);
        }
    }

    private static ChiseledBlockData parseStorage(Map<?, ?> storage) throws IOException {
        Object paletteObject = storage.get("palette");
        List<?> rawEntries;
        if (paletteObject instanceof Map<?, ?> paletteMap) {
            Object entries = paletteMap.get("entries");
            if (!(entries instanceof List<?> list)) throw new IOException("Missing palette entries");
            rawEntries = list;
        } else if (paletteObject instanceof List<?> list) {
            rawEntries = list;
        } else {
            throw new IOException("Invalid Chisels & Bits palette");
        }

        if (rawEntries.isEmpty() || rawEntries.size() > MAX_PALETTE_SIZE)
            throw new IOException("Invalid Chisels & Bits palette size: " + rawEntries.size());

        List<ChiseledBlockData.Material> palette = new ArrayList<>(rawEntries.size());
        for (Object entry : rawEntries) palette.add(parsePaletteEntry(entry));

        int bitWidth = ceilLog2(palette.size());
        Object packed = storage.get("data");
        BitSet bits;
        if (packed instanceof long[] longs) bits = BitSet.valueOf(longs);
        else if (packed instanceof byte[] bytes) bits = BitSet.valueOf(bytes);
        else throw new IOException("Invalid Chisels & Bits bit storage");

        int[] entries = new int[ChiseledBlockData.ENTRY_COUNT];
        if (bitWidth > 0) {
            for (int entry = 0; entry < entries.length; entry++) {
                int value = 0;
                int bitOffset = entry * bitWidth;
                for (int bit = 0; bit < bitWidth; bit++)
                    if (bits.get(bitOffset + bit)) value |= 1 << bit;
                entries[entry] = value < palette.size() ? value : 0;
            }
        }

        return new ChiseledBlockData(palette, entries);
    }

    private static ChiseledBlockData.Material parsePaletteEntry(Object rawEntry) throws IOException {
        if (!(rawEntry instanceof Map<?, ?> entry))
            throw new IOException("Invalid palette entry");

        Object information = entry.get("state");
        if (information instanceof Map<?, ?> stateWrapper && stateWrapper.containsKey("state"))
            information = stateWrapper;
        else
            information = entry;

        if (!(information instanceof Map<?, ?> info))
            throw new IOException("Invalid block information");

        Object state = info.get("state");
        boolean hasVariant = info.containsKey("variant");
        return new ChiseledBlockData.Material(parseBlockState(state), hasVariant);
    }

    private static BlockState parseBlockState(Object rawState) throws IOException {
        if (rawState instanceof String json) {
            try {
                return parseBlockStateJson(JsonParser.parseString(json));
            } catch (RuntimeException exception) {
                throw new IOException("Invalid legacy block state", exception);
            }
        }

        if (!(rawState instanceof Map<?, ?> state))
            throw new IOException("Invalid block state");

        Object name = first(state, "Name", "name");
        if (!(name instanceof String id) || id.isBlank())
            throw new IOException("Block state name is missing");

        Map<String, String> properties = parseProperties(first(state, "Properties", "properties"));
        return properties.isEmpty() ? new BlockState(Key.parse(id)) : new BlockState(Key.parse(id), properties);
    }

    private static BlockState parseBlockStateJson(JsonElement element) throws IOException {
        if (!element.isJsonObject()) throw new IOException("Legacy block state is not an object");
        JsonObject state = element.getAsJsonObject();
        JsonElement name = state.has("Name") ? state.get("Name") : state.get("name");
        if (name == null || !name.isJsonPrimitive()) throw new IOException("Legacy block state name is missing");

        Map<String, String> properties = new LinkedHashMap<>();
        JsonElement propertiesElement = state.has("Properties") ? state.get("Properties") : state.get("properties");
        if (propertiesElement != null && propertiesElement.isJsonObject()) {
            propertiesElement.getAsJsonObject().entrySet().forEach(e -> properties.put(e.getKey(), e.getValue().getAsString()));
        }
        String id = name.getAsString();
        return properties.isEmpty() ? new BlockState(Key.parse(id)) : new BlockState(Key.parse(id), properties);
    }

    private static Map<String, String> parseProperties(Object rawProperties) {
        Map<String, String> properties = new LinkedHashMap<>();
        if (rawProperties instanceof Map<?, ?> map) {
            map.forEach((key, value) -> {
                if (key != null && value != null) properties.put(String.valueOf(key), String.valueOf(value));
            });
        }
        return properties;
    }

    private static Object decompress(byte[] compressed) throws IOException {
        if (compressed.length == 0 || compressed.length > MAX_COMPRESSED_BYTES)
            throw new IOException("Invalid compressed payload size: " + compressed.length);

        try (InputStream source = new ByteArrayInputStream(compressed);
             InputStream lz4 = new LZ4FrameInputStream(source)) {
            return readNbt(readBounded(lz4, MAX_UNCOMPRESSED_BYTES));
        }
    }

    private static Object readNbt(byte[] bytes) throws IOException {
        if (bytes.length > MAX_UNCOMPRESSED_BYTES)
            throw new IOException("Uncompressed payload is too large: " + bytes.length);

        Exception firstFailure = null;
        try {
            Object direct = NBT.read(new ByteArrayInputStream(bytes), OBJECT);
            if (looksLikeStorageRoot(direct)) return direct;
        } catch (IOException | RuntimeException exception) {
            firstFailure = exception;
        }

        // BlueNBT expects the standard root-name field. NbtIo.writeAnyTag,
        // used by C&B 1.21.1+, omits it, so inject an empty name for parsing.
        try {
            if (bytes.length == 0) throw new IOException("Empty NBT payload");
            byte[] namedRoot = new byte[bytes.length + 2];
            namedRoot[0] = bytes[0];
            System.arraycopy(bytes, 1, namedRoot, 3, bytes.length - 1);
            return NBT.read(new ByteArrayInputStream(namedRoot), OBJECT);
        } catch (IOException | RuntimeException exception) {
            if (firstFailure != null) exception.addSuppressed(firstFailure);
            throw new IOException("Invalid Chisels & Bits NBT payload", exception);
        }
    }

    private static byte[] readBounded(InputStream input, int limit) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream(64 * 1024);
        byte[] buffer = new byte[8192];
        int read;
        while ((read = input.read(buffer)) >= 0) {
            if (output.size() > limit - read)
                throw new IOException("Decompressed payload exceeds safety limit");
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    private static boolean looksLikeStorageRoot(Object value) {
        return value instanceof Map<?, ?> map &&
                (map.get("storage") instanceof Map<?, ?> || map.get("chiseledData") instanceof Map<?, ?>);
    }

    private static byte[] findCompressedPayload(Object value, int depth) {
        if (depth > 8) return null;
        if (value instanceof byte[] bytes) return bytes;
        if (value instanceof Map<?, ?> map) {
            Object preferred = first(map, "payload", "compressedData", "data");
            byte[] found = findCompressedPayload(preferred, depth + 1);
            if (found != null) return found;
            for (Object nested : map.values()) {
                found = findCompressedPayload(nested, depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static Object first(Map<?, ?> map, String... keys) {
        for (String key : keys) if (map.containsKey(key)) return map.get(key);
        return null;
    }

    private static Number number(Object value) {
        return value instanceof Number number ? number : null;
    }

    private static int ceilLog2(int value) {
        return value <= 1 ? 0 : Integer.SIZE - Integer.numberOfLeadingZeros(value - 1);
    }

    record Result(ChiseledBlockData data, String error) {
        boolean isSuccess() { return data != null; }
    }

}
