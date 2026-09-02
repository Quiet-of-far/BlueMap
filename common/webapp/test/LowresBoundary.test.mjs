/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
import assert from "node:assert/strict";
import {LOWRES_VERTEX_SHADER} from "../src/js/map/lowres/LowresVertexShader.js";
import {LOWRES_FRAGMENT_SHADER} from "../src/js/map/lowres/LowresFragmentShader.js";
import {readFileSync} from "node:fs";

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
