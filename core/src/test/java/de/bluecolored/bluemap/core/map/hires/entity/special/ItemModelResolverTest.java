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
package de.bluecolored.bluemap.core.map.hires.entity.special;

import com.google.gson.JsonParser;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.PackVersion;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.mca.entity.ItemStackData;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemModelResolverTest {

    @Test
    void resolvesModernItemDefinitionToBlockModel() throws Exception {
        ResourcePack pack = new ResourcePack(new PackVersion(55, 0));
        Key itemId = Key.minecraft("white_concrete");
        pack.getItemDefinitions().put(itemId, JsonParser.parseString("""
                {"model":{"type":"minecraft:model","model":"minecraft:block/white_concrete"}}
                """).getAsJsonObject());

        assertEquals(List.of(new ResourcePath<Model>("minecraft:block/white_concrete")),
                new ItemModelResolver(pack).resolve(item(itemId)));
    }

    @Test
    void retainsGeneratedItemTintDefinitions() throws Exception {
        ResourcePack pack = new ResourcePack(new PackVersion(55, 0));
        Key itemId = Key.minecraft("potion");
        pack.getItemDefinitions().put(itemId, JsonParser.parseString("""
                {"model":{"type":"minecraft:model","model":"minecraft:item/potion","tints":[
                  {"type":"minecraft:potion","default":-13083194}
                ]}}
                """).getAsJsonObject());

        ItemModelResolver.ResolvedModel resolved = new ItemModelResolver(pack).resolveDetailed(item(itemId)).getFirst();
        assertEquals(new ResourcePath<Model>("minecraft:item/potion"), resolved.path());
        assertEquals(-13083194, resolved.tints().get(0).getAsJsonObject().get("default").getAsInt());
    }

    @Test
    void retainsLegacyItemModelFallback() throws Exception {
        ResourcePack pack = new ResourcePack(new PackVersion(15, 0));
        Key itemId = Key.minecraft("diamond");
        ResourcePath<Model> path = new ResourcePath<>("minecraft:item/diamond");
        pack.getModels().put(path, new Model());

        assertEquals(List.of(path), new ItemModelResolver(pack).resolve(item(itemId)));
    }

    @Test
    void selectsTheSavedDisplayContextAndRetainsSpecialModel() throws Exception {
        ResourcePack pack = new ResourcePack(new PackVersion(55, 0));
        Key itemId = Key.minecraft("trident");
        pack.getItemDefinitions().put(itemId, JsonParser.parseString("""
                {"model":{"type":"minecraft:select","property":"minecraft:display_context",
                  "cases":[{"when":"fixed","model":{"type":"minecraft:model","model":"minecraft:item/trident"}}],
                  "fallback":{"type":"minecraft:special","base":"minecraft:item/trident_in_hand",
                    "model":{"type":"minecraft:trident"}}}}
                """).getAsJsonObject());

        var resolver = new ItemModelResolver(pack);
        assertEquals(new ResourcePath<Model>("minecraft:item/trident"),
                resolver.resolveDetailed(item(itemId), "fixed").getFirst().path());
        var special = resolver.resolveDetailed(item(itemId), "thirdperson_righthand").getFirst();
        assertEquals("minecraft:trident", special.special().get("type").getAsString());
    }

    private static ItemStackData item(Key id) throws Exception {
        ItemStackData item = new ItemStackData();
        Field field = ItemStackData.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(item, id);
        return item;
    }
}
