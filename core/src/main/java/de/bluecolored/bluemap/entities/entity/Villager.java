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
package de.bluecolored.bluemap.entities.entity;

import de.bluecolored.bluenbt.NBTName;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.Map;

/**
 * The villager data compound has changed shape several times.  Keeping it as
 * an object map makes the entity reader forward compatible with both the
 * 1.14-era numeric Profession field and the modern namespaced strings.
 */
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString
@SuppressWarnings("FieldMayBeFinal")
public class Villager extends AgeEntity {

    @NBTName("VillagerData") Map<String, Object> villagerData = Map.of();
    @NBTName("Profession") Object legacyProfession;
    @NBTName("BiomeType") Object legacyType;

    public String getTypeName() {
        Object value = villagerData == null ? null : villagerData.get("type");
        if (value == null) value = legacyType;
        String type = value == null ? "plains" : value.toString();
        return cleanName(type, "plains");
    }

    public String getProfessionName() {
        Object value = villagerData == null ? null : villagerData.get("profession");
        if (value == null) value = legacyProfession;
        if (value instanceof Number number) {
            // Numeric profession values used by pre-VillagerData Anvil worlds
            // (0 farmer, 1 librarian, 2 priest, 3 blacksmith, 4 butcher).
            return switch (number.intValue()) {
                case 0 -> "farmer";
                case 1 -> "librarian";
                case 2 -> "cleric";
                case 3 -> "weaponsmith";
                case 4 -> "butcher";
                default -> "none";
            };
        }
        return cleanName(value == null ? "none" : value.toString(), "none");
    }

    public int getVillagerLevel() {
        Object value = villagerData == null ? null : villagerData.get("level");
        if (value instanceof Number number) return Math.max(1, Math.min(5, number.intValue()));
        try {
            return Math.max(1, Math.min(5, Integer.parseInt(String.valueOf(value))));
        } catch (RuntimeException ignored) {
            return 1;
        }
    }

    private static String cleanName(String value, String fallback) {
        if (value == null || value.isBlank()) return fallback;
        int separator = value.indexOf(':');
        if (separator >= 0) value = value.substring(separator + 1);
        return value.toLowerCase(java.util.Locale.ROOT);
    }
}
