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
package de.bluecolored.bluemap.entities.renderer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.bluecolored.bluemap.core.map.hires.entity.EntityRendererType;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.entities.entity.VanillaMob;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class VanillaMobResourceAuditTest {
    @Test
    void doesNotInferVindicatorAttackPoseFromItsSavedAxe() {
        VanillaMob neutral = new VanillaMob();
        assertFalse(VanillaMobRenderer.usesSeparateIllagerArms("vindicator", neutral));
        assertTrue(VanillaMobRenderer.usesSeparateIllagerArms("pillager", neutral));
    }

    @Test
    void auditsEveryBundledEntityStateAndGeneratedModel() throws IOException {
        Path root = extensionRoot();
        Path states = root.resolve("entitystates");
        Path models = root.resolve("models/entity/generated");

        try (var files = Files.list(states)) {
            assertEquals(139, files.filter(path -> path.toString().endsWith(".json")).count());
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

    @Test
    void staticPosesAndOverlayOriginsMatchVanilla() throws IOException {
        Path models = extensionRoot().resolve("models/entity/generated");
        for (String entity : new String[]{"skeleton", "stray", "bogged", "wither_skeleton",
                "zombie", "zombie_villager", "zombified_piglin", "husk", "drowned"}) {
            JsonObject model = JsonParser.parseString(Files.readString(models.resolve(entity + ".json"))).getAsJsonObject();
            for (var value : model.getAsJsonArray("elements")) {
                JsonObject element = value.getAsJsonObject();
                if (Set.of("left_arm", "right_arm").contains(element.get("name").getAsString()))
                    assertEquals(Set.of("skeleton", "stray", "bogged", "wither_skeleton").contains(entity)
                                    ? 0f : (float) (-Math.PI / 2.25),
                            element.getAsJsonArray("part_rotation").get(0).getAsFloat(), .0001f, entity);
            }
        }

        assertLayerAnchor(models, "drowned", "drowned_clothing", "right_arm");
        assertLayerAnchor(models, "skeleton", "stray_clothing", "right_arm");
        assertLayerAnchor(models, "bogged", "bogged_clothing", "right_arm");
        assertLayerAnchor(models, "wither", "wither_armor", "shoulders");

        JsonObject breeze = JsonParser.parseString(Files.readString(models.resolve("breeze.json"))).getAsJsonObject();
        assertEquals(19.75f, transformY(breeze, "head"), .0001f);
    }

    @Test
    void specialModelsRetainSourcePartsAndRestPoses() throws IOException {
        Path models = extensionRoot().resolve("models/entity/generated");
        JsonObject charge = JsonParser.parseString(Files.readString(
                models.resolve("projectiles/wind_charge.json"))).getAsJsonObject();
        assertEquals(3, charge.getAsJsonArray("elements").size());
        int windParts = 0;
        for (var value : charge.getAsJsonArray("elements"))
            if (value.getAsJsonObject().get("name").getAsString().equals("wind")) windParts++;
        assertEquals(2, windParts);

        JsonObject crystal = JsonParser.parseString(Files.readString(
                models.resolve("vehicles/end_crystal.json"))).getAsJsonObject();
        for (var value : crystal.getAsJsonArray("elements"))
            assertEquals(0f, value.getAsJsonObject().getAsJsonArray("transform").get(7).getAsFloat(), .0001f);

        JsonObject boat = JsonParser.parseString(Files.readString(
                models.resolve("vehicles/boat/oak.json"))).getAsJsonObject();
        JsonObject paddle = find(boat, "left_paddle");
        assertEquals(-.6544985f, paddle.getAsJsonArray("part_rotation").get(0).getAsFloat(), .0001f);
        assertNotEquals(0f, paddle.getAsJsonArray("part_rotation").get(1).getAsFloat(), .0001f);
    }

    private static void assertLayerAnchor(Path models, String base, String layer, String anchor) throws IOException {
        JsonObject baseJson = JsonParser.parseString(Files.readString(models.resolve(base + ".json"))).getAsJsonObject();
        JsonObject layerJson = JsonParser.parseString(Files.readString(
                models.resolve("layers").resolve(layer + ".json"))).getAsJsonObject();
        assertEquals(transformY(baseJson, anchor), transformY(layerJson, anchor), .0001f, layer);
    }

    private static float transformY(JsonObject model, String name) {
        return find(model, name).getAsJsonArray("transform").get(7).getAsFloat();
    }

    private static JsonObject find(JsonObject model, String name) {
        for (var value : model.getAsJsonArray("elements"))
            if (name.equals(value.getAsJsonObject().get("name").getAsString())) return value.getAsJsonObject();
        throw new AssertionError("missing model part " + name);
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
