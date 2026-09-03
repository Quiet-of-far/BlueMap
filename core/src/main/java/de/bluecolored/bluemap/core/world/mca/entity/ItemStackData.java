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
package de.bluecolored.bluemap.core.world.mca.entity;

import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluenbt.NBTName;
import lombok.Getter;

import java.util.Map;

@Getter
@SuppressWarnings("FieldMayBeFinal")
public class ItemStackData {
    Key id = Key.minecraft("air");
    int count = 1;
    @NBTName("Count") int legacyCount;
    Map<String, Object> tag = Map.of();
    Map<String, Object> components = Map.of();

    public ItemStackData() {}

    public ItemStackData(Key id) {
        this.id = id;
    }

    @SuppressWarnings("unchecked")
    public static ItemStackData from(Object value) {
        if (value instanceof ItemStackData item) return item;
        if (!(value instanceof Map<?, ?> map)) return null;
        Object rawId = map.get("id");
        if (rawId == null) rawId = map.get("Id");
        if (rawId == null) return null;
        ItemStackData item = new ItemStackData(Key.parse(String.valueOf(rawId)));
        Object count = map.containsKey("count") ? map.get("count") : map.get("Count");
        if (count instanceof Number number) item.count = number.intValue();
        Object tag = map.get("tag");
        if (tag instanceof Map<?, ?> tags) item.tag = (Map<String, Object>) tags;
        Object components = map.get("components");
        if (components instanceof Map<?, ?> values) item.components = (Map<String, Object>) values;
        return item;
    }

    public int getCount() {
        return legacyCount > 0 ? legacyCount : count;
    }

    public int mapId() {
        Object value = components.get("minecraft:map_id");
        if (value == null) value = components.get("map_id");
        if (value == null) value = tag.get("map");
        return value instanceof Number number ? number.intValue() : -1;
    }
}
