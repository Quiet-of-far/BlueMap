/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
package de.bluecolored.bluemap.core.resources.pack.resourcepack;

import de.bluecolored.bluemap.core.util.Key;
import lombok.Getter;

@Getter
@SuppressWarnings("FieldMayBeFinal")
public class PaintingVariant {
    private int width = 1;
    private int height = 1;
    private Key assetId;
}
