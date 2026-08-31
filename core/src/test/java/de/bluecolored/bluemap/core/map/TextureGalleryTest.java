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
package de.bluecolored.bluemap.core.map;

import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.Texture;
import de.bluecolored.bluemap.core.resources.pack.ResourcePool;
import de.bluecolored.bluemap.core.util.Key;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

class TextureGalleryTest {

    @Test
    void tracksDynamicTexturesUntilTheyArePersisted() throws Exception {
        TextureGallery gallery = new TextureGallery();
        Key key = Key.bluemap("dynamic-test");
        gallery.put(key, Texture.from(key, new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB)));
        assertTrue(gallery.isDirty());

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        gallery.writeTexturesFile(output);
        gallery.markClean();
        assertFalse(gallery.isDirty());

        TextureGallery restored = TextureGallery.readTexturesFile(new ByteArrayInputStream(output.toByteArray()));
        assertFalse(restored.isDirty());
        assertEquals(gallery.get(key), restored.get(key));
    }

    @Test
    void registersResourcePackTexturesOnlyWhenReferenced() throws Exception {
        ResourcePool<Texture> textures = new ResourcePool<>();
        Key unused = Key.bluemap("unused-test");
        Texture unusedTexture = Texture.from(unused, new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB));
        textures.put(unused, unusedTexture);

        TextureGallery gallery = new TextureGallery();
        gallery.setSource(textures);
        int missing = gallery.get(Key.bluemap("not-present"));
        int referenced = gallery.get(unused);

        assertEquals(0, missing);
        assertNotEquals(missing, referenced);
        assertEquals(referenced, gallery.get(unused));
        assertSame(unusedTexture, gallery.getTexture(unused));
    }
}
