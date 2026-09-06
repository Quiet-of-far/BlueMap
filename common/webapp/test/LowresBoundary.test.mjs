/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
import assert from "node:assert/strict";
import {LOWRES_VERTEX_SHADER} from "../src/js/map/lowres/LowresVertexShader.js";
import {LOWRES_FRAGMENT_SHADER} from "../src/js/map/lowres/LowresFragmentShader.js";
import {readFileSync} from "node:fs";
import {fillTransparentLowresHeights} from "../src/js/map/lowres/LowresBoundaryHeights.js";

assert.match(LOWRES_FRAGMENT_SHADER, /if \(color\.a <= 0\.0\) discard;/,
    "transparent lowres fragments must be clipped at every distance");
assert.doesNotMatch(LOWRES_FRAGMENT_SHADER, /distance < 800\.0 && color\.a/,
    "transparent clipping must not depend on camera distance");
assert.match(LOWRES_VERTEX_SHADER, /nearestVisibleHeight\(position\.xz\)/,
    "transparent boundary vertices must borrow visible terrain height");
assert.match(LOWRES_VERTEX_SHADER, /heightUnsigned - 65536\.0/,
    "negative 16-bit heights must use two's-complement decoding");
assert.match(LOWRES_FRAGMENT_SHADER, /heightUnsigned - 65536\.0/,
    "fragment shading must use the same signed-height decoding");

const loaderSource = readFileSync(new URL("../src/js/map/LowresTileLoader.js", import.meta.url), "utf8");
assert.match(loaderSource, /this\.tileSettings\.tileSize\.x \/ this\.segments\.x/,
    "the asynchronous loader must read tile settings from the instance");
assert.doesNotMatch(loaderSource, /value: new Vector2\(\s*tileSettings\.tileSize/,
    "the asynchronous loader must not close over the constructor parameter");

// A one-column island in a negative-height world must extend its encoded
// height across transparent coarse-grid vertices without changing alpha.
const pixels = new Uint8ClampedArray(5 * 2 * 4);
pixels[2 * 4 + 3] = 255;
const metadata = 5 * 4;
pixels[metadata + 2 * 4 + 1] = 0xff;
pixels[metadata + 2 * 4 + 2] = 0xc5; // signed -59
assert.equal(fillTransparentLowresHeights(pixels, 5, 2), true);
for (let x = 0; x < 5; x++) {
    assert.equal(pixels[x * 4 + 3], x === 2 ? 255 : 0, "colour alpha must be preserved");
    assert.equal(pixels[metadata + x * 4 + 1], 0xff);
    assert.equal(pixels[metadata + x * 4 + 2], 0xc5);
    if (x !== 2) assert.equal(pixels[metadata + x * 4 + 3], 255,
        'filled metadata must survive Canvas premultiplication');
}
assert.doesNotMatch(LOWRES_FRAGMENT_SHADER, /distance < 1000\.0 && texture\(hiresTileMap/);
assert.match(LOWRES_FRAGMENT_SHADER, /floor\(\(vWorldPosition.xz - hiresTileMap.translate\)/);

assert.equal(fillTransparentLowresHeights(new Uint8ClampedArray(3 * 2 * 4), 3, 2), false,
    "an entirely transparent lowres tile must not produce a visible mesh");
