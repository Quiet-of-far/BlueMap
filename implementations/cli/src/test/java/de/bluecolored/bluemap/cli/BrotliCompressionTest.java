/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.cli;

import de.bluecolored.bluemap.core.storage.compression.Compression;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class BrotliCompressionTest {

    @Test
    void qualityElevenRoundTrips() throws Exception {
        BrotliCompression.register();
        Compression compression = Compression.REGISTRY.get(BrotliCompression.KEY);
        assertEquals(".br", compression.getFileSuffix());

        byte[] original = "repeated static map payload ".repeat(200).getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream encoded = new ByteArrayOutputStream();
        try (var output = compression.compress(encoded)) {
            output.write(original);
        }

        byte[] decoded;
        try (var input = compression.decompress(new ByteArrayInputStream(encoded.toByteArray()))) {
            decoded = input.readAllBytes();
        }
        assertArrayEquals(original, decoded);
    }
}
