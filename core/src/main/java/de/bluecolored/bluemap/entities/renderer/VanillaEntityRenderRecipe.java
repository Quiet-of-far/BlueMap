/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.renderer;

import de.bluecolored.bluemap.entities.entity.ArmorStand;
import de.bluecolored.bluemap.entities.entity.VanillaMob;

import java.util.Set;

/** Version-selected renderer constants derived from vanilla client renderers. */
final class VanillaEntityRenderRecipe {
    private static final Set<String> HALF_SCALE_BABIES_1_21_1 = Set.of(
            "goat", "hoglin", "mooshroom", "panda", "piglin", "polar_bear", "rabbit",
            "sniffer", "strider", "turtle", "wolf", "zoglin", "zombified_piglin",
            "zombie", "zombie_villager", "husk", "drowned"
    );

    private final String version;

    private VanillaEntityRenderRecipe(String version) {
        this.version = version == null || version.isBlank() ? "1.21.1" : version;
    }

    static VanillaEntityRenderRecipe forVersion(String version) {
        return new VanillaEntityRenderRecipe(version);
    }

    float scale(String id, VanillaMob mob) {
        if (id.equals("slime") || id.equals("magma_cube")) return Math.max(1, mob.getSize() + 1);
        if (id.equals("phantom")) {
            int size = mob.getPhantomSize() != 0 ? mob.getPhantomSize() : mob.getSize();
            return 1f + Math.max(0, size) * 0.15f;
        }
        if (id.equals("wither"))
            return 2f - Math.min(220, Math.max(0, mob.getInvulnerableTicks())) / 220f * 0.5f;
        if (id.equals("elder_guardian")) return 2.35f;
        if (mob instanceof ArmorStand stand && stand.isSmall()) return 0.5f;
        if (mob.isBabyState() && HALF_SCALE_BABIES_1_21_1.contains(id)) return 0.5f;
        return 1f;
    }

    String version() {
        return version;
    }
}
