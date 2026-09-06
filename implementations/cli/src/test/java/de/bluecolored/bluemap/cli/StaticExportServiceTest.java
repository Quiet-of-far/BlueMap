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
package de.bluecolored.bluemap.cli;

import de.bluecolored.bluemap.core.storage.compression.Compression;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StaticExportServiceTest {

    @Test
    void safelyScalesAutomaticRenderThreads() {
        assertEquals(4, StaticExportService.resolveThreadCount(12, 3840L * 1024 * 1024));
        assertEquals(1, StaticExportService.resolveThreadCount(2, 1024L * 1024 * 1024));
        assertEquals(8, StaticExportService.resolveThreadCount(32, 16L * 1024 * 1024 * 1024));
        assertEquals(6, StaticExportService.resolveThreadCount(6));
    }

    @Test
    void keepsCaveCullingEnabledForCompatibleRequests() {
        var compatible = new StaticExportService.Request(Path.of("world"), Path.of("output"), "1.21.6",
                null, Set.of(), StaticExportService.Target.GENERIC, 4, false);
        var disabled = new StaticExportService.Request(Path.of("world"), Path.of("output"), "1.21.6",
                null, Set.of(), StaticExportService.Target.GENERIC, 4, false, false);

        assertTrue(compatible.caveCulling());
        assertEquals(false, disabled.caveCulling());
    }

    @Test
    void calculatesReportDataSizesInParallelWithoutChangingTotals(@TempDir Path root) throws Exception {
        BrotliCompression.register();
        Compression brotli = Compression.REGISTRY.get(BrotliCompression.KEY);
        byte[] first = "asymmetric-map-data".repeat(200).getBytes();
        byte[] second = "banner-and-sign-data".repeat(300).getBytes();
        writeBrotli(root.resolve("first.prbm.br"), first, brotli);
        writeBrotli(root.resolve("second.json.br"), second, brotli);

        StaticExportService.writeReport(root, StaticExportService.Target.GENERIC, Set.of("map"), 4, false);

        String report = Files.readString(root.resolve("export-report.json"));
        assertTrue(report.contains("\"rawBytes\": " + (first.length + second.length)));
        assertTrue(report.contains("\"gzipBaselineBytes\": " + (gzipSize(first) + gzipSize(second))));
        assertTrue(report.contains("\"files\": 2"));
        assertTrue(report.contains("\"caveCulling\": false"));
    }

    private static void writeBrotli(Path path, byte[] value, Compression compression) throws Exception {
        try (OutputStream out = compression.compress(Files.newOutputStream(path))) {
            out.write(value);
        }
    }

    private static int gzipSize(byte[] value) throws Exception {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(buffer)) {
            gzip.write(value);
        }
        return buffer.size();
    }
}
