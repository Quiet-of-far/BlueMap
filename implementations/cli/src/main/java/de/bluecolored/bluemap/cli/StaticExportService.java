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

import com.google.gson.GsonBuilder;
import de.bluecolored.bluemap.common.BlueMapService;
import de.bluecolored.bluemap.common.addons.AddonLoader;
import de.bluecolored.bluemap.common.config.BlueMapConfigManager;
import de.bluecolored.bluemap.common.rendermanager.MapUpdatePreparationTask;
import de.bluecolored.bluemap.common.rendermanager.RenderManager;
import de.bluecolored.bluemap.common.rendermanager.TileUpdateStrategy;
import de.bluecolored.bluemap.common.serverinterface.ServerWorld;
import de.bluecolored.bluemap.core.logger.Logger;
import de.bluecolored.bluemap.core.map.BmMap;
import de.bluecolored.bluemap.core.resources.pack.datapack.DataPack;
import de.bluecolored.bluemap.core.storage.compression.Compression;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.util.stream.CountingOutputStream;
import de.bluecolored.bluemap.core.map.hires.PRBMWriter;
import de.bluecolored.bluemap.entities.model.VanillaRenderCatalogMetadata;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Stream;
import java.util.zip.GZIPOutputStream;

public final class StaticExportService {

    public enum Target { GENERIC, GITHUB_PAGES, CLOUDFLARE_PAGES }

    public record Request(Path world, Path output, String minecraftVersion, Path config,
                          Set<Key> dimensions, Target target, int threads, boolean caveCulling, boolean force) {
        public Request(Path world, Path output, String minecraftVersion, Path config,
                       Set<Key> dimensions, Target target, int threads, boolean force) {
            this(world, output, minecraftVersion, config, dimensions, target, threads, true, force);
        }

        public Request(Path world, Path output, String minecraftVersion, Path config,
                       Set<Key> dimensions, Target target, boolean force) {
            this(world, output, minecraftVersion, config, dimensions, target, 0, true, force);
        }
    }

    public void export(Request request) throws Exception {
        Path world = request.world().toAbsolutePath().normalize();
        Path output = request.output().toAbsolutePath().normalize();
        validate(world, output, request.minecraftVersion());
        int renderThreads = resolveThreadCount(request.threads());
        Logger.global.logInfo("Static export will use " + renderThreads + " render threads.");
        if (Files.isDirectory(output) && !request.force()) {
            try (Stream<Path> files = Files.list(output)) {
                if (files.findAny().isPresent())
                    throw new IOException("Output directory is not empty (use --force): " + output);
            }
        }

        Path parent = output.getParent();
        if (parent == null) throw new IOException("Output directory must have a parent: " + output);
        Files.createDirectories(parent);
        String token = UUID.randomUUID().toString().substring(0, 8);
        Path staging = parent.resolve("." + output.getFileName() + ".staging-" + token);
        Path work = parent.resolve("." + output.getFileName() + ".work-" + token);
        Files.createDirectory(staging);
        Files.createDirectory(work);

        boolean published = false;
        try {
            Path configRoot = work.resolve("config");
            Path packs = configRoot.resolve("packs");
            Files.createDirectories(packs);
            copyOptionalPacks(request.config(), packs);
            AddonLoader.INSTANCE.tryLoadAddons(packs);

            BrotliCompression.register();
            createExportCoreConfig(configRoot, work.resolve("data"), renderThreads);
            createBrotliStorageConfig(configRoot, staging.resolve("maps"));

            List<ServerWorld> worlds = discoverWorlds(world, request.dimensions());
            if (worlds.isEmpty()) throw new IOException("No dimensions with region data found in " + world);

            BlueMapConfigManager configs = BlueMapConfigManager.builder()
                    .minecraftVersion(request.minecraftVersion())
                    .configRoot(configRoot)
                    .packsFolder(packs)
                    .usePluginConfig(false)
                    .useMetricsConfig(false)
                    .isCli(true)
                    .defaultDataFolder(work.resolve("data"))
                    .defaultWebroot(staging)
                    .autoConfigWorlds(worlds)
                    .build();
            if (!request.caveCulling())
                configs.getMapConfigs().values().forEach(map -> map.setCaveCulling(false));
            configs.getWebappConfig().setDataCompression("brotli");
            configs.getWebappConfig().setStaticExport(true);

            BlueMapService blueMap = new BlueMapService(configs);
            blueMap.createOrUpdateWebApp(true);
            blueMap.getOrLoadResourcePack();
            Map<String, BmMap> maps = blueMap.getOrLoadMaps(id -> true);
            renderAll(blueMap, maps);
            finalizeStaticFiles(staging, maps.keySet(), request.target());
            writeReport(staging, request.target(), maps.keySet(), renderThreads, request.caveCulling(),
                    request.minecraftVersion());
            publish(staging, output, request.force());
            published = true;
        } finally {
            deleteTree(work);
            if (!published)
                Logger.global.logWarning("Static export did not complete; staging files were kept at " + staging);
        }
    }

    private static void renderAll(BlueMapService blueMap, Map<String, BmMap> maps) throws InterruptedException {
        RenderManager manager = new RenderManager();
        maps.values().forEach(map -> manager.scheduleRenderTask(MapUpdatePreparationTask.builder()
                .map(map)
                .force(TileUpdateStrategy.FORCE_ALL)
                .taskConsumer(manager::scheduleRenderTaskNext)
                .build()));
        manager.start(blueMap.getConfig().getCoreConfig().resolveRenderThreadCount(),
                blueMap.getConfig().getCoreConfig().getRenderThreadPriority());
        try {
            manager.awaitIdle();
            maps.values().forEach(BmMap::save);
        } finally {
            manager.stop();
            manager.awaitShutdown();
        }
    }

    private static List<ServerWorld> discoverWorlds(Path world, Set<Key> selected) throws IOException {
        LinkedHashMap<Key, Path> dimensions = new LinkedHashMap<>();
        dimensions.put(DataPack.DIMENSION_OVERWORLD, world);
        dimensions.put(DataPack.DIMENSION_THE_NETHER, world.resolve("DIM-1"));
        dimensions.put(DataPack.DIMENSION_THE_END, world.resolve("DIM1"));
        Path customRoot = world.resolve("dimensions");
        if (Files.isDirectory(customRoot)) {
            try (Stream<Path> namespaces = Files.list(customRoot)) {
                for (Path namespace : namespaces.filter(Files::isDirectory).toList()) {
                    try (Stream<Path> values = Files.list(namespace)) {
                        for (Path value : values.filter(Files::isDirectory).toList())
                            dimensions.put(new Key(namespace.getFileName().toString(), value.getFileName().toString()), value);
                    }
                }
            }
        }

        List<ServerWorld> result = new ArrayList<>();
        for (Map.Entry<Key, Path> entry : dimensions.entrySet()) {
            if (!selected.isEmpty() && !selected.contains(entry.getKey())) continue;
            if (!Files.isDirectory(entry.getValue().resolve("region"))) continue;
            Key dimension = entry.getKey();
            result.add(new ServerWorld() {
                @Override public Path getWorldFolder() { return world; }
                @Override public Key getDimension() { return dimension; }
            });
        }
        return result;
    }

    private static void finalizeStaticFiles(Path staging, Set<String> maps, Target target) throws IOException {
        Files.writeString(staging.resolve(".nojekyll"), "", StandardCharsets.UTF_8);
        if (target == Target.CLOUDFLARE_PAGES)
            Files.writeString(staging.resolve("_headers"), "/maps/*\n  Cache-Control: public, max-age=31536000, immutable\n", StandardCharsets.UTF_8);
        Files.deleteIfExists(staging.resolve("sql.php"));
        try (Stream<Path> files = Files.walk(staging)) {
            for (Path path : files.filter(Files::isRegularFile).filter(path -> path.toString().endsWith(".map")).toList())
                Files.deleteIfExists(path);
        }
        for (String map : maps) {
            deleteTree(staging.resolve("maps").resolve(map).resolve("rstate"));
            Path live = staging.resolve("maps").resolve(map).resolve("live");
            Files.createDirectories(live);
            Files.writeString(live.resolve("players.json"), "{\"players\":[]}", StandardCharsets.UTF_8);
        }
    }

    static void writeReport(Path root, Target target, Set<String> maps, int threads) throws IOException {
        writeReport(root, target, maps, threads, true);
    }

    static void writeReport(Path root, Target target, Set<String> maps, int threads,
                            boolean caveCulling) throws IOException {
        writeReport(root, target, maps, threads, caveCulling, "unknown");
    }

    static void writeReport(Path root, Target target, Set<String> maps, int threads,
                            boolean caveCulling, String minecraftVersion) throws IOException {
        long files;
        long bytes;
        long largest;
        long brotliBytes = 0;
        long rawDataBytes = 0;
        long gzipBaselineDataBytes = 0;
        String largestFile = null;
        Compression brotli = Objects.requireNonNull(Compression.REGISTRY.get(BrotliCompression.KEY));
        List<Path> regular;
        try (Stream<Path> stream = Files.walk(root)) {
            regular = stream.filter(Files::isRegularFile).toList();
        }
        files = regular.size();
        bytes = 0;
        largest = 0;
        int reportThreads = Math.max(1, Math.min(threads, 8));
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                reportThreads, reportThreads, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(Math.max(2, reportThreads * 2)),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
        List<Future<FileSizes>> futures = new ArrayList<>(regular.size());
        try {
            for (Path path : regular)
                futures.add(executor.submit(() -> measureFile(root, path, brotli)));
            for (Future<FileSizes> future : futures) {
                try {
                    FileSizes sizes = future.get();
                    bytes += sizes.storedBytes();
                    if (sizes.storedBytes() > largest) {
                        largest = sizes.storedBytes();
                        largestFile = sizes.relativePath();
                    }
                    brotliBytes += sizes.brotliBytes();
                    rawDataBytes += sizes.rawBytes();
                    gzipBaselineDataBytes += sizes.gzipBytes();
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof IOException ioException) throw ioException;
                    throw new IOException("Failed to calculate static-export size report", cause);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Interrupted while calculating static-export size report", exception);
                }
            }
        } finally {
            executor.shutdownNow();
        }
        List<String> warnings = new ArrayList<>();
        if (target == Target.GITHUB_PAGES && bytes > 1024L * 1024 * 1024)
            warnings.add("Output exceeds the GitHub Pages 1 GiB published-site limit.");
        if (target == Target.CLOUDFLARE_PAGES && files > 20_000)
            warnings.add("Output exceeds the Cloudflare Pages free-plan file limit (20,000).");
        if (target == Target.CLOUDFLARE_PAGES && largest > 25L * 1024 * 1024)
            warnings.add("At least one asset exceeds the Cloudflare Pages 25 MiB file limit.");
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("generatedAt", Instant.now().toString());
        report.put("target", target.name().toLowerCase(Locale.ROOT));
        report.put("maps", maps);
        report.put("caveCulling", caveCulling);
        report.put("prbmVersion", PRBMWriter.FORMAT_VERSION);
        report.put("minecraftSourceVersion", minecraftVersion);
        report.put("vanillaRenderCatalog", Map.of(
                "baselineVersion", VanillaRenderCatalogMetadata.BASELINE_VERSION,
                "sourceClientSha1", VanillaRenderCatalogMetadata.SOURCE_CLIENT_SHA1,
                "sha256", VanillaRenderCatalogMetadata.CATALOG_SHA256
        ));
        report.put("files", files);
        report.put("bytes", bytes);
        report.put("dataSize", Map.of(
                "rawBytes", rawDataBytes,
                "gzipBaselineBytes", gzipBaselineDataBytes,
                "brotliBytes", brotliBytes,
                "brotliSavingsVsGzipBytes", gzipBaselineDataBytes - brotliBytes
        ));
        report.put("largestFileBytes", largest);
        report.put("largestFile", largestFile);
        report.put("optimizations", List.of(
                "brotli-quality-11",
                "indexed-prbm",
                "referenced-textures-only",
                "no-source-maps",
                "lazy-brotli-wasm-fallback"
        ));
        report.put("warnings", warnings);
        Files.writeString(root.resolve("export-report.json"), new GsonBuilder().setPrettyPrinting().create().toJson(report));
    }

    private static FileSizes measureFile(Path root, Path path, Compression brotli) throws IOException {
        long storedBytes = Files.size(path);
        String relativePath = root.relativize(path).toString().replace('\\', '/');
        if (!path.toString().endsWith(".br"))
            return new FileSizes(relativePath, storedBytes, 0, 0, 0);
        CountingOutputStream gzipBytes = new CountingOutputStream(OutputStream.nullOutputStream());
        long rawBytes;
        try (InputStream compressed = Files.newInputStream(path);
             InputStream decompressed = brotli.decompress(compressed);
             GZIPOutputStream gzip = new GZIPOutputStream(gzipBytes)) {
            rawBytes = decompressed.transferTo(gzip);
            gzip.finish();
            return new FileSizes(relativePath, storedBytes, storedBytes, rawBytes, gzipBytes.getCount());
        }
    }

    private record FileSizes(String relativePath, long storedBytes, long brotliBytes,
                             long rawBytes, long gzipBytes) {}

    private static void publish(Path staging, Path output, boolean force) throws IOException {
        if (Files.exists(output)) {
            boolean nonEmpty;
            try (Stream<Path> files = Files.list(output)) { nonEmpty = files.findAny().isPresent(); }
            if (nonEmpty && !force) throw new IOException("Output directory is not empty (use --force): " + output);
            if (nonEmpty) {
                String timestamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(java.time.ZoneId.systemDefault()).format(Instant.now());
                Files.move(output, output.resolveSibling(output.getFileName() + ".backup-" + timestamp));
            } else {
                Files.delete(output);
            }
        }
        try {
            Files.move(staging, output, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(staging, output);
        }
    }

    private static void validate(Path world, Path output, String version) throws IOException {
        if (!Files.isRegularFile(world.resolve("level.dat"))) throw new IOException("Not a Minecraft save: " + world);
        if (version == null || version.isBlank()) throw new IOException("--minecraft-version is required");
        if (output.startsWith(world) || world.startsWith(output))
            throw new IOException("World and output directories must not contain each other");
    }

    private static void copyOptionalPacks(Path config, Path target) throws IOException {
        if (config == null) return;
        Path source = config.resolve("packs");
        if (!Files.isDirectory(source)) return;
        try (Stream<Path> files = Files.walk(source)) {
            for (Path path : files.toList()) {
                Path relative = source.relativize(path);
                Path destination = target.resolve(relative);
                if (Files.isDirectory(path)) Files.createDirectories(destination);
                else if (Files.isRegularFile(path)) Files.copy(path, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private static void createBrotliStorageConfig(Path configRoot, Path mapRoot) throws IOException {
        Path storages = configRoot.resolve("storages");
        Files.createDirectories(storages);
        String escapedRoot = mapRoot.toAbsolutePath().normalize().toString()
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
        Files.writeString(storages.resolve("file.conf"), """
                storage-type: file
                root: "%s"
                compression: "%s"
                atomic: true
                """.formatted(escapedRoot, BrotliCompression.KEY.getFormatted()), StandardCharsets.UTF_8);
    }

    private static void createExportCoreConfig(Path configRoot, Path dataRoot, int threads) throws IOException {
        String escapedData = dataRoot.toAbsolutePath().normalize().toString()
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
        Files.writeString(configRoot.resolve("core.conf"), """
                # The export command is an explicit request to download the Minecraft resources
                # needed for this one-shot render. They remain in the temporary export workspace.
                accept-download: true
                data: "%s"
                render-thread-count: %d
                render-thread-priority: 5
                scan-for-mod-resources: true
                metrics: false
                """.formatted(escapedData, threads), StandardCharsets.UTF_8);
    }

    static int resolveThreadCount(int requested) {
        if (requested < 0) throw new IllegalArgumentException("threads must not be negative");
        if (requested > 0) return requested;
        return resolveThreadCount(Runtime.getRuntime().availableProcessors(), Runtime.getRuntime().maxMemory());
    }

    static int resolveThreadCount(int processors, long maxHeapBytes) {
        int cpuLimit = Math.max(1, processors - 1);
        long heapMiB = Math.max(1, maxHeapBytes / (1024L * 1024L));
        int heapLimit = (int) Math.max(1, (heapMiB - 512L) / 768L);
        return Math.max(1, Math.min(8, Math.min(cpuLimit, heapLimit)));
    }

    private static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) return;
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file); return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                if (exc != null) throw exc;
                Files.delete(dir); return FileVisitResult.CONTINUE;
            }
        });
    }
}
