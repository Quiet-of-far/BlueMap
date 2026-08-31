/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.core.resources.pack.resourcepack.atlas;

import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.Texture;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.VillagerHat;
import de.bluecolored.bluemap.core.util.Key;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VillagerTextureMetaTest {
    @TempDir Path temp;

    @Test
    void loadsVillagerHatMetadataAlongsideAnimation() throws Exception {
        Path image = temp.resolve("farmer.png");
        ImageIO.write(new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB), "png", image.toFile());
        Files.writeString(temp.resolve("farmer.png.mcmeta"), """
                {"animation":{"frametime":2},"villager":{"hat":"full"}}
                """);

        Texture texture = new ExposedSource().read(image);
        assertEquals(VillagerHat.FULL, texture.getVillagerHat());
        assertEquals(2, texture.getAnimation().getFrametime());
    }

    private static final class ExposedSource extends Source {
        Texture read(Path path) throws Exception {
            return loadTexture(Key.minecraft("entity/villager/profession/farmer"), path);
        }
    }
}
