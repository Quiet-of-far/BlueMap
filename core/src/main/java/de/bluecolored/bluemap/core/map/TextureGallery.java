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

import com.google.gson.*;
import de.bluecolored.bluemap.core.resources.adapter.ResourcesGson;
import de.bluecolored.bluemap.core.resources.pack.ResourcePool;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.texture.Texture;
import de.bluecolored.bluemap.core.util.Key;
import org.jetbrains.annotations.Nullable;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

public class TextureGallery {

    private static final Gson GSON = ResourcesGson.addAdapter(new GsonBuilder())
            .setFieldNamingPolicy(FieldNamingPolicy.IDENTITY)
            .create();

    private final Map<Key, TextureMapping> textureMappings;
    private volatile @Nullable ResourcePool<Texture> textureSource;
    private int nextId;
    private volatile boolean dirty;

    public TextureGallery() {
        this.textureMappings = new HashMap<>();
        this.nextId = 0;
        this.dirty = false;
    }

    public void clear() {
        this.textureMappings.clear();
        this.nextId = 0;
        this.dirty = true;
    }

    /**
     * Whether a resource-pack texture-source is attached. Used to distinguish a genuinely missing
     * texture from a gallery without any pack (e.g. in unit tests).
     */
    public boolean hasSource() {
        return this.textureSource != null;
    }

    /**
     * Whether a texture with this resource-path is available, either from the loaded resource-pack
     * or from dynamically registered textures. Unlike {@link #get(Key)} this never assigns a new id,
     * so it can be used to check texture availability before rendering.
     */
    public boolean contains(@Nullable Key textureResourcePath) {
        if (textureResourcePath == null) return false;
        ResourcePool<Texture> source = this.textureSource;
        if (source != null && source.containsKey(textureResourcePath)) return true;
        synchronized (this) {
            return this.textureMappings.containsKey(textureResourcePath);
        }
    }

    public synchronized int get(@Nullable Key textureResourcePath) {
        if (textureResourcePath == null) textureResourcePath = ResourcePack.MISSING_TEXTURE;
        TextureMapping mapping = textureMappings.get(textureResourcePath);
        if (mapping == null && textureSource != null) {
            Texture texture = textureSource.get(textureResourcePath);
            if (texture != null) {
                put(textureResourcePath, texture);
                mapping = textureMappings.get(textureResourcePath);
            }
        }
        return mapping != null ? mapping.getId() : 0;
    }

    /**
     * Returns the decoded texture for a resource path, loading it from the
     * attached resource pool on first access.  Renderers that build a
     * content-derived texture (for example the villager profession layers)
     * need the image rather than only the atlas id.
     */
    public synchronized @Nullable Texture getTexture(@Nullable Key textureResourcePath) {
        if (textureResourcePath == null) return null;
        TextureMapping mapping = textureMappings.get(textureResourcePath);
        if (mapping == null && textureSource != null) {
            Texture texture = textureSource.get(textureResourcePath);
            if (texture != null) {
                put(textureResourcePath, texture);
                mapping = textureMappings.get(textureResourcePath);
            }
        }
        return mapping == null ? null : mapping.getTexture();
    }

    /**
     * Makes resource-pack textures available without assigning ids until a renderer actually references them.
     */
    public synchronized void setSource(ResourcePool<Texture> texturePool) {
        this.textureSource = texturePool;
        Texture missing = texturePool.get(ResourcePack.MISSING_TEXTURE);
        put(ResourcePack.MISSING_TEXTURE, missing == null ? ResourcePack.MISSING_TEXTURE.getResource() : missing);
    }

    public synchronized void put(Key key, Texture texture) {
        textureMappings.compute(key, (r, mapping) -> {
            if (mapping == null) {
                dirty = true;
                return new TextureMapping(nextId++, texture);
            } else if (texture != null && mapping.getTexture() != texture) {
                mapping.setTexture(texture);
                dirty = true;
            }
            return mapping;
        });
    }

    public boolean isDirty() {
        return dirty;
    }

    public void markClean() {
        dirty = false;
    }

    public synchronized void put(ResourcePool<Texture> texturePool) {
        this.put(ResourcePack.MISSING_TEXTURE, ResourcePack.MISSING_TEXTURE.getResource()); // put this first
        texturePool.entrySet()
                .stream()
                .sorted(Comparator
                        .comparing((Map.Entry<Key, Texture> entry) ->  {
                            Texture texture = entry.getValue();
                            return texture != null && texture.getColorPremultiplied().a < 1f;
                        })
                        .thenComparing(entry -> entry.getKey().getFormatted())
                )
                .forEach(entry -> put(entry.getKey(), entry.getValue()));
    }

    public void writeTexturesFile(OutputStream out) throws IOException {
        Texture[] textures = new Texture[nextId];
        Arrays.fill(textures, Texture.MISSING);

        this.textureMappings.forEach((textureResourcePath, mapping) -> {
            int ordinal = mapping.getId();
            Texture texture = mapping.getTexture();
            if (texture == null) texture = Texture.missing(textureResourcePath);
            textures[ordinal] = texture;
        });

        try (Writer writer = new OutputStreamWriter(out, StandardCharsets.UTF_8)) {
            GSON.toJson(textures, Texture[].class, writer);
        } catch (JsonIOException ex) {
            throw new IOException(ex);
        }
    }

    public static TextureGallery readTexturesFile(InputStream in) throws IOException {
        TextureGallery gallery = new TextureGallery();
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            Texture[] textures = GSON.fromJson(reader, Texture[].class);
            if (textures == null) throw new IOException("Texture data is empty!");
            gallery.nextId = textures.length;
            for (int ordinal = 0; ordinal < textures.length; ordinal++) {
                Texture texture = textures[ordinal];
                if (texture != null && texture.getKey() != null) {
                    gallery.textureMappings.putIfAbsent(texture.getKey(), new TextureMapping(ordinal, texture));
                }
            }
            gallery.markClean();
        } catch (JsonParseException ex) {
            throw new IOException(ex);
        }
        return gallery;
    }

    static class TextureMapping {
        private final int id;
        private @Nullable Texture texture;

        public TextureMapping(int id, @Nullable Texture texture) {
            this.id = id;
            this.texture = texture;
        }

        public int getId() {
            return id;
        }

        public @Nullable Texture getTexture() {
            return texture;
        }

        public void setTexture(@Nullable Texture texture) {
            this.texture = texture;
        }

    }

}
