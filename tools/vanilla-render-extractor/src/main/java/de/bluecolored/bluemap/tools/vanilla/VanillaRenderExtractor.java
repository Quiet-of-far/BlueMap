/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.tools.vanilla;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Acquires and verifies Mojang-owned inputs used to reproduce vanilla entity rendering.
 * Decompiled sources and client artifacts remain in the user's build cache and are never
 * copied into a BlueMap distribution.
 */
public final class VanillaRenderExtractor {
    static final URI MANIFEST = URI.create("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json");
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final Path cache;
    private final Path output;
    private final boolean offline;

    private VanillaRenderExtractor(Path cache, Path output, boolean offline) {
        this.cache = cache;
        this.output = output;
        this.offline = offline;
    }

    public static void main(String[] args) throws Exception {
        Arguments parsed = Arguments.parse(args);
        Path cache = Path.of(System.getProperty("user.home"), ".gradle", "caches", "rebluemap", "vanilla-render");
        VanillaRenderExtractor extractor = new VanillaRenderExtractor(cache, parsed.output(), parsed.offline());
        JsonObject manifest = readJson(extractor.fetchUnverified(MANIFEST, cache.resolve("version_manifest_v2.json")));
        for (String version : resolveVersions(manifest, parsed.versions())) extractor.generate(manifest, version);
    }

    private void generate(JsonObject manifest, String versionId) throws Exception {
        Files.createDirectories(cache);
        Files.createDirectories(output.resolve(versionId));

        JsonObject version = findVersion(manifest, versionId);
        String versionSha = requiredString(version, "sha1");
        Path versionJson = fetch(new Artifact(URI.create(requiredString(version, "url")), versionSha, 0),
                cache.resolve("objects").resolve(versionSha));
        JsonObject detail = readJson(versionJson);

        JsonObject downloads = detail.getAsJsonObject("downloads");
        Artifact client = artifact(downloads, "client");
        Artifact mappings = artifact(downloads, "client_mappings");
        Artifact assets = artifact(detail, "assetIndex");

        Path clientJar = fetch(client, objectPath(client));
        Path mappingsFile = fetch(mappings, objectPath(mappings));
        Path assetIndex = fetch(assets, objectPath(assets));

        Map<String, String> namedClasses = parseOfficialMappings(mappingsFile);
        Catalog catalog = inspectClient(clientJar, namedClasses);
        JsonObject lock = new JsonObject();
        lock.addProperty("schema", 2);
        lock.addProperty("extractor", "bytecode-closure-v2");
        lock.addProperty("minecraftVersion", versionId);
        lock.addProperty("versionJsonSha1", versionSha);
        lock.add("client", client.toJson());
        lock.add("clientMappings", mappings.toJson());
        lock.add("assetIndex", assets.toJson());
        lock.addProperty("mappedClassCount", namedClasses.size());
        lock.addProperty("modelClassCount", catalog.models().size());
        lock.addProperty("rendererClassCount", catalog.renderers().size());

        writeJson(output.resolve(versionId).resolve("sources-lock.json"), lock);
        writeJson(output.resolve(versionId).resolve("source-catalog.json"), catalog.toJson());
        System.out.printf("Generated verified vanilla render source catalog for %s (%d models, %d renderers)%n",
                versionId, catalog.models().size(), catalog.renderers().size());
    }

    private Path objectPath(Artifact artifact) {
        return cache.resolve("objects").resolve(artifact.sha1());
    }

    private Path fetchUnverified(URI uri, Path target) throws IOException, InterruptedException {
        if (Files.isRegularFile(target)) return target;
        if (offline) throw new IOException("Offline cache miss: " + target);
        Files.createDirectories(target.getParent());
        Path temporary = target.resolveSibling(target.getFileName() + ".part");
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofMinutes(2)).GET().build();
        HttpResponse<Path> response = http.send(request, HttpResponse.BodyHandlers.ofFile(temporary));
        if (response.statusCode() / 100 != 2) throw new IOException("HTTP " + response.statusCode() + " for " + uri);
        Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        return target;
    }

    private Path fetch(Artifact artifact, Path target) throws Exception {
        if (Files.isRegularFile(target)) {
            try {
                verify(target, artifact);
                return target;
            } catch (IOException invalid) {
                if (offline) throw invalid;
                Files.delete(target);
            }
        }
        if (offline) throw new IOException("Offline cache miss: " + artifact.uri());
        Files.createDirectories(target.getParent());
        Path temporary = target.resolveSibling(target.getFileName() + ".part");
        HttpRequest request = HttpRequest.newBuilder(artifact.uri()).timeout(Duration.ofMinutes(10)).GET().build();
        HttpResponse<Path> response = http.send(request, HttpResponse.BodyHandlers.ofFile(temporary));
        if (response.statusCode() / 100 != 2) throw new IOException("HTTP " + response.statusCode() + " for " + artifact.uri());
        verify(temporary, artifact);
        Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        return target;
    }

    static void verify(Path path, Artifact artifact) throws Exception {
        if (artifact.size() > 0 && Files.size(path) != artifact.size())
            throw new IOException("Size mismatch for " + path + ": expected " + artifact.size() + ", got " + Files.size(path));
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        try (InputStream in = Files.newInputStream(path)) {
            byte[] buffer = new byte[64 * 1024];
            for (int read; (read = in.read(buffer)) >= 0; ) digest.update(buffer, 0, read);
        }
        String actual = HexFormat.of().formatHex(digest.digest());
        if (!actual.equalsIgnoreCase(artifact.sha1()))
            throw new IOException("SHA-1 mismatch for " + path + ": expected " + artifact.sha1() + ", got " + actual);
    }

    private static JsonObject findVersion(JsonObject manifest, String id) throws IOException {
        for (JsonElement element : manifest.getAsJsonArray("versions")) {
            JsonObject version = element.getAsJsonObject();
            if (id.equals(requiredString(version, "id"))) return version;
        }
        throw new IOException("Minecraft version is not present in official manifest: " + id);
    }

    static List<String> resolveVersions(JsonObject manifest, List<String> selectors) throws IOException {
        List<String> available = new ArrayList<>();
        for (JsonElement element : manifest.getAsJsonArray("versions")) {
            JsonObject version = element.getAsJsonObject();
            if ("release".equals(requiredString(version, "type")))
                available.add(requiredString(version, "id"));
        }
        List<String> result = new ArrayList<>();
        for (String selector : selectors) {
            int separator = selector.indexOf("..");
            if (separator < 0) {
                if (!available.contains(selector)) throw new IOException("Not a formal Minecraft release: " + selector);
                if (!result.contains(selector)) result.add(selector);
                continue;
            }
            String oldest = selector.substring(0, separator);
            String newest = selector.substring(separator + 2);
            int oldestIndex = available.indexOf(oldest);
            int newestIndex = available.indexOf(newest);
            if (oldestIndex < 0 || newestIndex < 0)
                throw new IOException("Release range endpoint is missing: " + selector);
            int from = Math.min(oldestIndex, newestIndex);
            int to = Math.max(oldestIndex, newestIndex);
            List<String> range = new ArrayList<>(available.subList(from, to + 1));
            java.util.Collections.reverse(range); // deterministic oldest-to-newest output
            for (String id : range) if (!result.contains(id)) result.add(id);
        }
        return result;
    }

    private static Artifact artifact(JsonObject parent, String member) throws IOException {
        JsonObject value = parent.getAsJsonObject(member);
        if (value == null) throw new IOException("Version metadata has no " + member + " artifact");
        return new Artifact(URI.create(requiredString(value, "url")), requiredString(value, "sha1"),
                value.has("size") ? value.get("size").getAsLong() : 0L);
    }

    private static String requiredString(JsonObject object, String name) throws IOException {
        if (object == null || !object.has(name)) throw new IOException("Missing JSON member: " + name);
        return object.get(name).getAsString();
    }

    private static JsonObject readJson(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return GSON.fromJson(reader, JsonObject.class);
        }
    }

    private static void writeJson(Path path, JsonElement json) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, GSON.toJson(json) + "\n", StandardCharsets.UTF_8);
    }

    /** Parses Mojang's ProGuard mapping header: named class -> obfuscated class. */
    static Map<String, String> parseOfficialMappings(Path path) throws IOException {
        Map<String, String> result = new HashMap<>();
        for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            if (line.isBlank() || Character.isWhitespace(line.charAt(0)) || !line.endsWith(":")) continue;
            int arrow = line.indexOf(" -> ");
            if (arrow < 0) continue;
            String named = line.substring(0, arrow);
            String obfuscated = line.substring(arrow + 4, line.length() - 1).replace('.', '/');
            result.put(obfuscated, named);
        }
        return result;
    }

    static Catalog inspectClient(Path jarPath, Map<String, String> names) throws IOException {
        List<ClassEntry> models = new ArrayList<>();
        List<ClassEntry> renderers = new ArrayList<>();
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (!entry.getName().endsWith(".class")) continue;
                try (InputStream in = jar.getInputStream(entry)) {
                    ClassReader reader = new ClassReader(in);
                    String named = names.get(reader.getClassName());
                    if (named == null) continue;
                    ClassEntry value = inspectClass(reader, named, names);
                    if (named.startsWith("net.minecraft.client.model.")) models.add(value);
                    if (named.startsWith("net.minecraft.client.renderer.entity.")
                            || named.startsWith("net.minecraft.client.renderer.blockentity.")) renderers.add(value);
                }
            }
        }
        Comparator<ClassEntry> comparator = Comparator.comparing(ClassEntry::named);
        models.sort(comparator);
        renderers.sort(comparator);
        return new Catalog(models, renderers);
    }

    static ClassEntry inspectClass(ClassReader reader, String named, Map<String, String> names) {
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        Set<String> references = new TreeSet<>();
        Set<String> resources = new TreeSet<>();
        addReference(references, names, node.superName);
        if (node.interfaces != null) for (String value : node.interfaces) addReference(references, names, value);

        node.methods.forEach(method -> {
            for (AbstractInsnNode instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call) addReference(references, names, call.owner);
                else if (instruction instanceof FieldInsnNode field) addReference(references, names, field.owner);
                else if (instruction instanceof TypeInsnNode type) addReference(references, names, type.desc);
                else if (instruction instanceof LdcInsnNode constant) {
                    if (constant.cst instanceof Type type) addReference(references, names, type.getInternalName());
                    if (constant.cst instanceof String text && isRenderResource(text))
                        resources.add(normalizeResource(text));
                }
            }
        });
        references.remove(named);
        return new ClassEntry(named, node.name, node.superName,
                List.copyOf(references), List.copyOf(resources));
    }

    private static void addReference(Set<String> target, Map<String, String> names, String internalName) {
        if (internalName == null) return;
        String named = names.get(internalName);
        if (named != null && (named.startsWith("net.minecraft.client.model.")
                || named.startsWith("net.minecraft.client.renderer."))) target.add(named);
    }

    static boolean isRenderResource(String value) {
        String normalized = normalizeResource(value);
        return normalized.startsWith("entity/") || normalized.startsWith("textures/entity/")
                || normalized.startsWith("item/") || normalized.startsWith("textures/item/");
    }

    static String normalizeResource(String value) {
        String result = value.replace('\\', '/');
        if (result.startsWith("minecraft:")) result = result.substring("minecraft:".length());
        if (result.startsWith("textures/")) result = result.substring("textures/".length());
        if (result.endsWith(".png")) result = result.substring(0, result.length() - 4);
        return result;
    }

    record Artifact(URI uri, String sha1, long size) {
        JsonObject toJson() {
            JsonObject json = new JsonObject();
            json.addProperty("url", uri.toString());
            json.addProperty("sha1", sha1);
            json.addProperty("size", size);
            return json;
        }
    }

    record ClassEntry(String named, String obfuscated, String superObfuscated,
                      List<String> references, List<String> resourcePaths) {
        JsonObject toJson() {
            JsonObject json = new JsonObject();
            json.addProperty("name", named);
            json.addProperty("obfuscatedName", obfuscated);
            if (superObfuscated != null) json.addProperty("superObfuscatedName", superObfuscated);
            JsonArray referenceArray = new JsonArray();
            references.forEach(referenceArray::add);
            json.add("references", referenceArray);
            JsonArray resourceArray = new JsonArray();
            resourcePaths.forEach(resourceArray::add);
            json.add("resourcePaths", resourceArray);
            return json;
        }
    }

    record Catalog(List<ClassEntry> models, List<ClassEntry> renderers) {
        JsonObject toJson() {
            JsonObject json = new JsonObject();
            json.addProperty("schema", 2);
            JsonArray modelArray = new JsonArray();
            models.forEach(model -> modelArray.add(model.toJson()));
            JsonArray rendererArray = new JsonArray();
            renderers.forEach(renderer -> rendererArray.add(renderer.toJson()));
            json.add("models", modelArray);
            json.add("renderers", rendererArray);
            TreeSet<String> closure = new TreeSet<>();
            models.forEach(model -> closure.addAll(model.resourcePaths()));
            renderers.forEach(renderer -> closure.addAll(renderer.resourcePaths()));
            JsonArray resourceArray = new JsonArray();
            closure.forEach(resourceArray::add);
            json.add("resourceClosure", resourceArray);
            return json;
        }
    }

    record Arguments(List<String> versions, Path output, boolean offline) {
        static Arguments parse(String[] args) {
            List<String> versions = List.of("1.21.1");
            Path output = Path.of("build", "catalogs");
            boolean offline = false;
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--versions" -> versions = List.of(args[++i].split(","));
                    case "--output" -> output = Path.of(args[++i]);
                    case "--offline" -> offline = true;
                    default -> throw new IllegalArgumentException("Unknown argument: " + args[i]);
                }
            }
            return new Arguments(versions, output, offline);
        }
    }
}
