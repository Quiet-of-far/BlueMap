/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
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
    /** Wither spawn/charge timer; non-zero uses the charged armor layer. */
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
            if (rawBase instanceof Number number && number.floatValue() > 0f) return number.floatValue();
        }
        return vanillaDefault;
    }

    public boolean isWitherPowered() {
        return !Float.isNaN(health) && health <= maxHealth(300f) * 0.5f;
    }
}
