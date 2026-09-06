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
                    assertTrue(determinant > 0f, file + " / " + element.getName()
                            + " must preserve front-face winding, determinant=" + determinant);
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

    @Test
    void usesVanillaStaticPosesForProblematicModels() throws IOException {
        Model spider = readModel(modelRoot().resolve("spider.json"));
        assertEquals(8, elementsWithRotation(spider));
        assertEquals((float) -Math.PI / 4f,
                elementsNamed(spider, "right_front_leg").getFirst().getPartRotation().getZ(), 0.001f);

        Model parrot = readModel(modelRoot().resolve("parrot.json"));
        assertEquals(0.4937f, elementsNamed(parrot, "body").getFirst().getPartRotation().getX(), 0.001f);
        assertEquals((float) -Math.PI,
                elementsNamed(parrot, "left_wing").getFirst().getPartRotation().getY(), 0.001f);

        Model dolphin = readModel(modelRoot().resolve("dolphin.json"));
        MatrixM4f fin = elementsNamed(dolphin, "left_fin").getFirst().getTransformMatrix();
        assertEquals(0.4330127f, fin.m01, 0.0001f);
        assertEquals(-0.8660254f, fin.m10, 0.0001f);
        assertEquals(-0.8660254f, fin.m21, 0.0001f);
        assertTrue(Math.abs(fin.m01) > 0.4f && Math.abs(fin.m12) > 0.4f,
                "multi-axis fin rotation must use ModelPart's ZYX order");

        Model dragon = readModel(modelRoot().resolve("ender_dragon.json"));
        assertEquals(2, elementsNamed(dragon, "neck0").size());
        assertEquals(2, elementsNamed(dragon, "neck4").size());
        assertEquals(2, elementsNamed(dragon, "tail11").size());
        assertTrue(dragon.getElements().length >= 60, "static dragon must retain its neck and tail chains");

        Model zombie = readModel(modelRoot().resolve("zombie.json"));
        assertEquals((float) (-Math.PI / 2.25),
                elementsNamed(zombie, "right_arm").getFirst().getPartRotation().getX(), 0.001f);
        Model skeleton = readModel(modelRoot().resolve("skeleton.json"));
        assertEquals(0f,
                elementsNamed(skeleton, "right_arm").getFirst().getPartRotation().getX(), 0.001f);
        Model pillager = readModel(modelRoot().resolve("pillager.json"));
        assertEquals(-1.2f, elementsNamed(pillager, "right_arm").getFirst().getPartRotation().getX(), 0.001f);

        for (String layer : new String[]{"slime_outer", "breeze_wind", "stray_clothing"}) {
            Model overlay = readModel(modelRoot().resolve("layers").resolve(layer + ".json"));
            assertTrue(overlay.getElements().length > 0, layer);
            assertNotNull(overlay.getElements()[0].getFaces().values().iterator().next().getUvVertices(), layer);
        }
    }

    @Test
    void keepsExactEntityUvsDeformationAndZeroThicknessPlanes() throws IOException {
        Model villager = readModel(modelRoot().resolve("villager.json"));
        Face north = elementsNamed(villager, "head").getFirst().getFaces()
                .get(de.bluecolored.bluemap.core.util.Direction.NORTH);
        assertNotNull(north.getUvVertices());
        assertEquals(8, north.getUvVertices().length);
        assertNotEquals(north.getUvVertices()[0], north.getUvVertices()[2],
                "per-vertex U coordinates must preserve ModelPart orientation");

        Model sniffer = readModel(modelRoot().resolve("sniffer.json"));
        boolean hasZeroThickness = false;
        for (Element element : sniffer.getElements()) {
            if (element.getFrom().getX() == element.getTo().getX()
                    || element.getFrom().getY() == element.getTo().getY()
                    || element.getFrom().getZ() == element.getTo().getZ()) {
                hasZeroThickness = true;
                break;
            }
        }
        assertTrue(hasZeroThickness, "no-cull entity planes must not be inflated to artificial boxes");
    }

    private static int elementsWithRotation(Model model) {
        int count = 0;
        for (Element element : model.getElements())
            if (!element.getPartRotation().equals(com.flowpowered.math.vector.Vector3f.ZERO)) count++;
        return count;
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
