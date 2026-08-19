/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.cli;

import com.aayushatharva.brotli4j.Brotli4jLoader;
import com.aayushatharva.brotli4j.decoder.BrotliInputStream;
import com.aayushatharva.brotli4j.encoder.BrotliOutputStream;
import com.aayushatharva.brotli4j.encoder.Encoder;
import de.bluecolored.bluemap.core.storage.compression.BufferedCompression;
import de.bluecolored.bluemap.core.storage.compression.Compression;
import de.bluecolored.bluemap.core.util.Key;

final class BrotliCompression {

    static final Key KEY = new Key("bluemap-cli", "brotli-11");

    private BrotliCompression() {}

    static synchronized void register() {
        if (Compression.REGISTRY.get(KEY) != null) return;
        Brotli4jLoader.ensureAvailability();
        Compression.REGISTRY.register(new BufferedCompression(
                KEY,
                "br",
                ".br",
                output -> new BrotliOutputStream(output, new Encoder.Parameters().setQuality(11)),
                BrotliInputStream::new
        ));
    }
}
