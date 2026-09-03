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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VanillaMobResourceAuditTest {
    @Test
    void auditsEveryBundledEntityStateAndGeneratedModel() throws IOException {
        Path root = extensionRoot();
        Path states = root.resolve("entitystates");
        Path models = root.resolve("models/entity/generated");

        try (var files = Files.list(states)) {
            assertEquals(91, files.filter(path -> path.toString().endsWith(".json")).count());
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
        assertEquals(47, stateDriven);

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

        try (var files = Files.list(models)) {
            for (Path model : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(model)).getAsJsonObject();
                assertTrue(json.has("textures") && json.getAsJsonObject("textures").size() > 0, model.toString());
                assertTrue(json.has("elements") && !json.getAsJsonArray("elements").isEmpty(), model.toString());
            }
        }
    }

    private static Path extensionRoot() {
        Path root = Path.of("src/main/resourceExtensions/assets/minecraft");
        return Files.isDirectory(root) ? root : Path.of("core").resolve(root);
    }
}
