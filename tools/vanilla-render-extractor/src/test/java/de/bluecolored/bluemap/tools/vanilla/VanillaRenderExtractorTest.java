/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.tools.vanilla;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
}
