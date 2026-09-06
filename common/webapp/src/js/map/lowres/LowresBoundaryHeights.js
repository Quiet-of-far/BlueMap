/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */

/**
 * Copies height/light metadata from the nearest generated column into every
 * transparent column. The colour alpha is deliberately left unchanged, so
 * those columns are still clipped and remain non-interactive.
 *
 * The PNG consists of two equally sized planes: colour, then metadata.
 * Returns false for an entirely transparent tile.
 */
export function fillTransparentLowresHeights(pixels, width, imageHeight) {
    const height = imageHeight / 2;
    if (!Number.isInteger(height) || pixels.length !== width * imageHeight * 4)
        throw new Error("Invalid BlueMap lowres texture dimensions");

    const count = width * height;
    const nearest = new Int32Array(count);
    nearest.fill(-1);
    const queue = new Int32Array(count);
    let head = 0, tail = 0;

    for (let index = 0; index < count; index++) {
        if (pixels[index * 4 + 3] !== 0) {
            nearest[index] = index;
            queue[tail++] = index;
        }
    }
    if (tail === 0) return false;

    const visit = (from, target) => {
        if (nearest[target] !== -1) return;
        nearest[target] = nearest[from];
        queue[tail++] = target;
    };
    while (head < tail) {
        const index = queue[head++];
        const x = index % width, z = Math.floor(index / width);
        if (x > 0) visit(index, index - 1);
        if (x + 1 < width) visit(index, index + 1);
        if (z > 0) visit(index, index - width);
        if (z + 1 < height) visit(index, index + width);
    }

    const metadataOffset = count * 4;
    for (let index = 0; index < count; index++) {
        if (pixels[index * 4 + 3] !== 0) continue;
        const source = metadataOffset + nearest[index] * 4;
        const target = metadataOffset + index * 4;
        pixels[target] = pixels[source];
        pixels[target + 1] = pixels[source + 1];
        pixels[target + 2] = pixels[source + 2];
        // Unwritten PNG metadata is fully transparent. Canvas would otherwise
        // premultiply the copied height bytes back to zero when uploading it.
        pixels[target + 3] = 255;
    }
    return true;
}

/** Prepares an already loaded Three.js texture for stable coarse-grid edges. */
export function prepareLowresBoundaryTexture(texture) {
    if (typeof document === "undefined" || !texture?.image) return true;
    const image = texture.image;
    const canvas = document.createElement("canvas");
    canvas.width = image.width;
    canvas.height = image.height;
    const context = canvas.getContext("2d", {willReadFrequently: true});
    context.drawImage(image, 0, 0);
    const data = context.getImageData(0, 0, canvas.width, canvas.height);
    const visible = fillTransparentLowresHeights(data.data, canvas.width, canvas.height);
    if (visible) context.putImageData(data, 0, 0);
    texture.image = canvas;
    texture.needsUpdate = true;
    return visible;
}
