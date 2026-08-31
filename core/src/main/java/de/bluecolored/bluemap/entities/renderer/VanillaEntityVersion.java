/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.renderer;

import de.bluecolored.bluemap.core.logger.Logger;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Compact model/resource family selector for supported Minecraft clients. */
final class VanillaEntityVersion {
    private static final Pattern RELEASE = Pattern.compile("^(\\d+)\\.(\\d+)(?:\\.(\\d+))?.*$");

    enum Family { LEGACY, COMPONENTS, VARIANT_REGISTRIES, MODERN }

    static Family family(String version) {
        if (version == null || version.isBlank()) return Family.MODERN;
        Matcher matcher = RELEASE.matcher(version);
        if (!matcher.matches()) {
            Logger.global.noFloodWarning("unknown-entity-model-version-" + version,
                    "Unknown Minecraft version '%s'; using the nearest resource-backed entity model family."
                            .formatted(version));
            return Family.MODERN;
        }
        int major = Integer.parseInt(matcher.group(1));
        int minor = Integer.parseInt(matcher.group(2));
        int patch = matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3));
        if (major >= 26) return Family.MODERN;
        if (major != 1 || minor < 20 || minor == 20 && patch < 5) return Family.LEGACY;
        if (minor == 20 || minor == 21 && patch < 5) return Family.COMPONENTS;
        if (minor == 21) return Family.VARIANT_REGISTRIES;
        return Family.MODERN;
    }

    private VanillaEntityVersion() {}
}
