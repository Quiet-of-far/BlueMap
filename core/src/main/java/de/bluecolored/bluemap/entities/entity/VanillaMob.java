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
import lombok.Getter;

import java.util.Map;
import java.util.List;

/**
 * Forward-compatible snapshot of persistent vanilla mob appearance fields.
 * Fields deliberately use tolerant object types because Mojang migrated a
 * number of numeric variants to namespaced registry values after 1.20.5.
 */
@Getter
@SuppressWarnings("FieldMayBeFinal")
public class VanillaMob extends AgeEntity {
    @NBTName("IsBaby") boolean baby;
    @NBTName("Variant") Object legacyVariant;
    @NBTName("variant") Object variant;
    @NBTName("Type") Object type;
    @NBTName("RabbitType") int rabbitType;
    @NBTName("MainGene") Object mainGene;
    @NBTName("HiddenGene") Object hiddenGene;
    @NBTName("Color") int color = -1;
    @NBTName("CollarColor") int collarColor = 14;
    @NBTName("Size") int size;
    @NBTName("PhantomSize") int phantomSize;
    @NBTName("Saddle") boolean saddle;
    @NBTName("SaddleItem") Map<String, Object> saddleItem = Map.of();
    @NBTName("ChestedHorse") boolean chested;
    @NBTName("Powered") boolean powered;
    @NBTName("powered") boolean poweredLowercase;
    @NBTName("Angry") boolean angry;
    @NBTName("AngerTime") int angerTime;
    @NBTName("Tame") boolean tame;
    @NBTName("Owner") Object owner;
    @NBTName("OwnerUUID") Object ownerUuid;
    @NBTName("HasLeftHorn") boolean hasLeftHorn = true;
    @NBTName("HasRightHorn") boolean hasRightHorn = true;
    @NBTName("NoAI") boolean noAi;
    /** Optional persistent mirrors used by command-created/static showcase mobs. */
    @NBTName("Aggressive") boolean aggressive;
    @NBTName("Sheared") boolean sheared;
    /** Spawn timer controls the skin flash/scale, independently of armor. */
    @NBTName("Invul") int invulnerableTicks;
    @NBTName("Health") float health = Float.NaN;
    @NBTName("attributes") List<Map<String, Object>> attributes = List.of();
    @NBTName("Attributes") List<Map<String, Object>> legacyAttributes = List.of();

    public boolean isBabyState() {
        return baby || getAge() < 0;
    }

    public String variantName() {
        Object value = variant != null ? variant : legacyVariant != null ? legacyVariant : type;
        if (value == null) return "";
        String text = value.toString().toLowerCase(java.util.Locale.ROOT);
        int separator = text.indexOf(':');
        return separator < 0 ? text : text.substring(separator + 1);
    }

    public boolean isTamed() {
        return tame || owner != null || ownerUuid != null;
    }

    public boolean isAngryState() {
        return angry || angerTime > 0;
    }

    public boolean isPoweredState() {
        return powered || poweredLowercase;
    }

    public boolean isAggressiveState() {
        return aggressive;
    }

    public boolean hasSaddle() {
        return saddle || saddleItem != null && !saddleItem.isEmpty();
    }

    public float maxHealth(float vanillaDefault) {
        List<Map<String, Object>> values = attributes == null || attributes.isEmpty()
                ? legacyAttributes : attributes;
        if (values == null) return vanillaDefault;
        for (Map<String, Object> attribute : values) {
            Object rawId = attribute.containsKey("id") ? attribute.get("id") : attribute.get("Name");
            if (rawId == null || !rawId.toString().endsWith("max_health")) continue;
            Object rawBase = attribute.containsKey("base") ? attribute.get("base") : attribute.get("Base");
            if (rawBase instanceof Number number && number.floatValue() > 0f) {
                double base = number.doubleValue(), additions = 0, baseMultiplier = 0, totalMultiplier = 1;
                Object rawModifiers = attribute.containsKey("modifiers") ? attribute.get("modifiers") : attribute.get("Modifiers");
                if (rawModifiers instanceof List<?> modifiers) for (Object raw : modifiers) {
                    if (!(raw instanceof Map<?, ?> modifier)) continue;
                    Object amount = modifier.containsKey("amount") ? modifier.get("amount") : modifier.get("Amount");
                    Object operation = modifier.containsKey("operation") ? modifier.get("operation") : modifier.get("Operation");
                    if (!(amount instanceof Number n) || !Double.isFinite(n.doubleValue())) continue;
                    String op = String.valueOf(operation);
                    switch (op) {
                        case "0", "add_value" -> additions += n.doubleValue();
                        case "1", "add_multiplied_base" -> baseMultiplier += n.doubleValue();
                        case "2", "add_multiplied_total" -> totalMultiplier *= 1 + n.doubleValue();
                        default -> { }
                    }
                }
                double result = (base + additions) * (1 + baseMultiplier) * totalMultiplier;
                return Double.isFinite(result) ? (float) Math.max(1, Math.min(1024, result)) : vanillaDefault;
            }
        }
        return vanillaDefault;
    }

    public boolean isWitherPowered() {
        return !Float.isNaN(health) && health <= maxHealth(300f) * 0.5f;
    }

    public boolean usesWitherInvulnerableTexture() {
        return invulnerableTicks > 0 && (invulnerableTicks > 80 || invulnerableTicks / 5 % 2 != 1);
    }
}
