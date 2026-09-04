/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.renderer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.bluecolored.bluemap.core.map.hires.entity.EntityRendererType;
import de.bluecolored.bluemap.core.util.Key;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class VanillaMobResourceAuditTest {
    @Test
    void auditsEveryBundledEntityStateAndGeneratedModel() throws IOException {
        Path root = extensionRoot();
        Path states = root.resolve("entitystates");
        Path models = root.resolve("models/entity/generated");

        try (var files = Files.list(states)) {
            assertEquals(135, files.filter(path -> path.toString().endsWith(".json")).count());
        }

        int stateDriven = 0;
        try (var files = Files.list(states)) {
            for (Path state : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(state)).getAsJsonObject();
                assertFalse(json.getAsJsonArray("parts").isEmpty(), state.toString());
                for (var value : json.getAsJsonArray("parts")) {
                    JsonObject part = value.getAsJsonObject();
                    if (part.has("model")) {
                        String resource = part.get("model").getAsString();
                        String path = resource.substring(resource.indexOf(':') + 1);
                        assertTrue(Files.exists(root.resolve("models").resolve(path + ".json")),
                                state + " -> " + resource);
                    }
                    if (part.has("renderer")) {
                        Key renderer = Key.parse(part.get("renderer").getAsString());
                        assertTrue(EntityRendererType.REGISTRY.get(renderer) != null, state + " -> " + renderer);
                        if (renderer.equals(Key.minecraft("vanilla_mob"))) stateDriven++;
                    }
                }
            }
        }
        assertEquals(48, stateDriven);

        Path layers = models.resolve("layers");
        for (String layer : new String[]{
                "slime_outer", "breeze_wind", "warden_pulsating_spots", "wither_armor",
                "stray_clothing", "bogged_clothing", "drowned_clothing"
        }) {
            Path model = layers.resolve(layer + ".json");
            assertTrue(Files.exists(model), "missing generated vanilla layer " + layer);
            JsonObject json = JsonParser.parseString(Files.readString(model)).getAsJsonObject();
            assertTrue(json.has("elements") && !json.getAsJsonArray("elements").isEmpty(), model.toString());
        }

        for (String vehicle : new String[]{
                "minecart", "end_crystal", "boat/oak", "boat/bamboo",
                "chest_boat/oak", "chest_boat/bamboo"
        }) {
            Path model = models.resolve("vehicles").resolve(vehicle + ".json");
            assertTrue(Files.exists(model), "missing static vehicle model " + vehicle);
            JsonObject json = JsonParser.parseString(Files.readString(model)).getAsJsonObject();
            assertTrue(json.has("elements") && !json.getAsJsonArray("elements").isEmpty(), model.toString());
            assertTrue(json.has("textures") && json.getAsJsonObject("textures").has("0"), model.toString());
        }
        JsonObject raft = JsonParser.parseString(Files.readString(
                models.resolve("vehicles/boat/bamboo.json"))).getAsJsonObject();
        Set<String> raftParts = Set.of("bottom", "left_paddle", "right_paddle");
        for (var value : raft.getAsJsonArray("elements")) {
            assertTrue(raftParts.contains(value.getAsJsonObject().get("name").getAsString()),
                    "bamboo raft must not reuse the wooden boat hull");
        }

        try (var files = Files.list(models)) {
            for (Path model : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(model)).getAsJsonObject();
                assertTrue(json.has("textures") && json.getAsJsonObject("textures").size() > 0, model.toString());
                assertTrue(json.has("elements") && !json.getAsJsonArray("elements").isEmpty(), model.toString());
            }
        }
    }

    @Test
    void generatedModelsUseVanillaPolygonUvLayout() throws IOException {
        Path models = extensionRoot().resolve("models/entity/generated");
        try (var files = Files.walk(models)) {
            for (Path path : files.filter(file -> file.toString().endsWith(".json")).toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
                assertEquals(2, json.get("entity_uv_layout").getAsInt(), path.toString());
            }
        }

        JsonObject villager = JsonParser.parseString(Files.readString(models.resolve("villager.json"))).getAsJsonObject();
        JsonObject head = villager.getAsJsonArray("elements").get(0).getAsJsonObject();
        assertArrayEquals(new float[]{6f, 4.5f, 4f, 4.5f, 4f, 2f, 6f, 2f},
                floats(head.getAsJsonObject("faces").getAsJsonObject("east").getAsJsonArray("uv_vertices")));
        assertArrayEquals(new float[]{2f, 0f, 4f, 0f, 4f, 2f, 2f, 2f},
                floats(head.getAsJsonObject("faces").getAsJsonObject("up").getAsJsonArray("uv_vertices")));
    }

    private static float[] floats(com.google.gson.JsonArray values) {
        float[] result = new float[values.size()];
        for (int i = 0; i < result.length; i++) result[i] = values.get(i).getAsFloat();
        return result;
    }

    private static Path extensionRoot() {
        Path root = Path.of("src/main/resourceExtensions/assets/minecraft");
        return Files.isDirectory(root) ? root : Path.of("core").resolve(root);
    }
}
