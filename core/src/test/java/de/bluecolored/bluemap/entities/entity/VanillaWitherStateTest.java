/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.entity;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VanillaWitherStateTest {
    @Test void spawnSkinFlashesIndependentlyOfArmor() {
        VanillaMob mob = new VanillaMob(); mob.health = 300;
        mob.invulnerableTicks = 220;
        assertTrue(mob.usesWitherInvulnerableTexture()); assertFalse(mob.isWitherPowered());
        mob.invulnerableTicks = 75; assertFalse(mob.usesWitherInvulnerableTexture());
        mob.invulnerableTicks = 70; assertTrue(mob.usesWitherInvulnerableTexture());
        mob.invulnerableTicks = 0; mob.health = 100;
        assertFalse(mob.usesWitherInvulnerableTexture()); assertTrue(mob.isWitherPowered());
    }

    @Test void attributeModifiersContributeToHalfHealthBoundary() {
        VanillaMob mob = new VanillaMob();
        mob.attributes = List.of(Map.of("id","minecraft:generic.max_health","base",100,
                "modifiers",List.of(Map.of("operation","add_value","amount",50),
                Map.of("operation","add_multiplied_base","amount",.5),
                Map.of("operation","add_multiplied_total","amount",1))));
        assertEquals(450f, mob.maxHealth(300));
        mob.health=225; assertTrue(mob.isWitherPowered());
        mob.health=226; assertFalse(mob.isWitherPowered());
    }
    @Test
    void armorUsesHealthRatherThanSpawnInvulnerability() {
        VanillaMob mob = new VanillaMob();
        mob.invulnerableTicks = 220;
        mob.health = 151f;
        assertFalse(mob.isWitherPowered());
        mob.health = 150f;
        assertTrue(mob.isWitherPowered(), "the exact half-health boundary is powered");

        mob.attributes = List.of(Map.of("id", "minecraft:generic.max_health", "base", 400.0));
        assertEquals(400f, mob.maxHealth(300f));
        mob.health = 201f;
        assertFalse(mob.isWitherPowered());
        mob.health = 200f;
        assertTrue(mob.isWitherPowered());
    }
}
