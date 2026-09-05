/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.tools.vanilla;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class VanillaRenderExtractorTest {
    @Test
    void parsesOfficialClassMappingsWithoutMembers() throws Exception {
        Path file = Files.createTempFile("official-mappings", ".txt");
        Files.writeString(file, "net.minecraft.client.model.PigModel -> abc:\n" +
                "    1:1:void setupAnim():4:4 -> a\n" +
                "net.minecraft.client.renderer.entity.PigRenderer -> def:\n", StandardCharsets.UTF_8);
        Map<String, String> mappings = VanillaRenderExtractor.parseOfficialMappings(file);
        assertEquals("net.minecraft.client.model.PigModel", mappings.get("abc"));
        assertEquals("net.minecraft.client.renderer.entity.PigRenderer", mappings.get("def"));
        assertEquals(2, mappings.size());
    }

    @Test
    void rejectsArtifactWithWrongDigest() throws Exception {
        Path file = Files.createTempFile("vanilla-artifact", ".bin");
        Files.writeString(file, "not the expected file", StandardCharsets.UTF_8);
        var artifact = new VanillaRenderExtractor.Artifact(java.net.URI.create("https://example.invalid/a"),
                "0000000000000000000000000000000000000000", Files.size(file));
        assertThrows(java.io.IOException.class, () -> VanillaRenderExtractor.verify(file, artifact));
    }

    @Test
    void expandsFormalReleaseRangesOldestFirst() throws Exception {
        JsonObject manifest = com.google.gson.JsonParser.parseString("""
                {"versions":[
                  {"id":"26.1","type":"release"},
                  {"id":"1.21.2-pre1","type":"snapshot"},
                  {"id":"1.21.1","type":"release"},
                  {"id":"1.20.5","type":"release"},
                  {"id":"1.19.4","type":"release"}
                ]}
                """).getAsJsonObject();
        assertIterableEquals(java.util.List.of("1.19.4", "1.20.5", "1.21.1", "26.1"),
                VanillaRenderExtractor.resolveVersions(manifest, java.util.List.of("1.19.4..26.1")));
    }

    @Test
    void normalizesRendererTextureConstantsIntoAResourceClosure() {
        assertTrue(VanillaRenderExtractor.isRenderResource("textures/entity/enchanting_table_book.png"));
        assertEquals("entity/enchanting_table_book",
                VanillaRenderExtractor.normalizeResource("minecraft:textures/entity/enchanting_table_book.png"));
        assertEquals("entity/projectiles/arrow",
                VanillaRenderExtractor.normalizeResource("textures/entity/projectiles/arrow.png"));
        assertFalse(VanillaRenderExtractor.isRenderResource("sounds/entity/cow.ogg"));
    }
}
