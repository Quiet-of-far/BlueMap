/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.core.resources.pack.resourcepack.model;

import de.bluecolored.bluemap.core.resources.adapter.ResourcesGson;
import de.bluecolored.bluemap.core.util.math.MatrixM4f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GeneratedEntityModelTransformTest {

    @Test
    void preservesVillagerArmAndHatRimRotations() throws IOException {
        Model model = readModel(modelRoot().resolve("villager.json"));
        List<Element> arms = elementsNamed(model, "arms");
        List<Element> hatRim = elementsNamed(model, "hat_rim");

        assertEquals(3, arms.size());
        assertEquals(-0.75f, arms.getFirst().getPartRotation().getX(), 0.00001f);
        assertEquals(1, hatRim.size());
        assertEquals((float) -Math.PI / 2f, hatRim.getFirst().getPartRotation().getX(), 0.00001f);

        assertTrue(Math.abs(arms.getFirst().getTransformMatrix().m12) > 0.6f,
                "crossed arms must not remain axis-aligned");
        assertTrue(Math.abs(hatRim.getFirst().getTransformMatrix().m12) > 0.99f,
                "hat rim must be rotated onto the horizontal plane");
    }

    @Test
    void everyGeneratedTransformPreservesWinding() throws IOException {
        int rotatedParts = 0;
        try (var files = Files.list(modelRoot())) {
            for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                Model model = readModel(file);
                for (Element element : model.getElements()) {
                    MatrixM4f matrix = element.getTransformMatrix();
                    assertNotNull(matrix, file + " / " + element.getName());
                    float determinant =
                            matrix.m00 * (matrix.m11 * matrix.m22 - matrix.m12 * matrix.m21)
                            - matrix.m01 * (matrix.m10 * matrix.m22 - matrix.m12 * matrix.m20)
                            + matrix.m02 * (matrix.m10 * matrix.m21 - matrix.m11 * matrix.m20);
                    assertEquals(1f, determinant, 0.0001f, file + " / " + element.getName());
                    if (!element.getPartRotation().equals(com.flowpowered.math.vector.Vector3f.ZERO)) rotatedParts++;
                }
            }
        }
        assertTrue(rotatedParts > 30, "expected the full rotated-part model set to be audited");
    }

    @Test
    void copiedElementsRetainTheirBakedTransform() throws IOException {
        Model model = readModel(modelRoot().resolve("villager.json"));
        for (Element element : model.getElements()) {
            Element copy = element.copy();
            assertNotNull(copy.getTransformMatrix(), element.getName());
            MatrixM4f expected = element.getTransformMatrix();
            MatrixM4f actual = copy.getTransformMatrix();
            assertArrayEquals(new float[]{
                    expected.m00, expected.m01, expected.m02, expected.m03,
                    expected.m10, expected.m11, expected.m12, expected.m13,
                    expected.m20, expected.m21, expected.m22, expected.m23,
                    expected.m30, expected.m31, expected.m32, expected.m33
            }, new float[]{
                    actual.m00, actual.m01, actual.m02, actual.m03,
                    actual.m10, actual.m11, actual.m12, actual.m13,
                    actual.m20, actual.m21, actual.m22, actual.m23,
                    actual.m30, actual.m31, actual.m32, actual.m33
            }, 0.00001f, element.getName());
        }
    }

    private static List<Element> elementsNamed(Model model, String name) {
        List<Element> result = new ArrayList<>();
        for (Element element : model.getElements())
            if (name.equals(element.getName())) result.add(element);
        return result;
    }

    private static Model readModel(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path)) {
            return ResourcesGson.INSTANCE.fromJson(reader, Model.class);
        }
    }

    private static Path modelRoot() {
        Path path = Path.of("src/main/resourceExtensions/assets/minecraft/models/entity/generated");
        if (Files.isDirectory(path)) return path;
        return Path.of("core").resolve(path);
    }
}
