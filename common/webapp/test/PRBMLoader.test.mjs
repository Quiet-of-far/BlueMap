/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 */
import assert from "node:assert/strict";
import {PRBMLoader} from "../src/js/map/hires/PRBMLoader.js";

const bytes = new Uint8Array(80);
const view = new DataView(bytes.buffer);
bytes[0] = 1;
bytes[1] = 0x80 | 1; // indexed, uint16 indices, one attribute
bytes.set([3, 0, 0], 2); // three vertices
bytes.set([3, 0, 0], 5); // three indices

let offset = 8;
bytes.set(new TextEncoder().encode("position\0"), offset);
offset += 9;
bytes[offset++] = 0x21; // float vec3
offset = 20;
for (let i = 0; i < 9; i++) {
    view.setFloat32(offset, i, true);
    offset += 4;
}
view.setUint16(offset, 0, true); offset += 2;
view.setUint16(offset, 1, true); offset += 2;
view.setUint16(offset, 2, true); offset += 2;
offset = 64; // material groups are aligned after the index array
view.setInt32(offset, 7, true); offset += 4;
view.setInt32(offset, 0, true); offset += 4;
view.setInt32(offset, 3, true); offset += 4;
view.setInt32(offset, -1, true);

const geometry = new PRBMLoader().parse(bytes.buffer);
assert.equal(geometry.index.count, 3);
assert.deepEqual(geometry.groups, [{materialIndex: 7, materialFlags: 0, start: 0, count: 3}]);

const v2 = new Uint8Array(84);
v2.set(bytes.subarray(0, 64));
v2[0] = 2;
const v2view = new DataView(v2.buffer);
offset = 64;
v2view.setInt32(offset, 7, true); offset += 4;
v2view.setInt32(offset, 0x19, true); offset += 4;
v2view.setInt32(offset, 0, true); offset += 4;
v2view.setInt32(offset, 3, true); offset += 4;
v2view.setInt32(offset, -1, true);
const geometryV2 = new PRBMLoader().parse(v2.buffer);
assert.equal(geometryV2.userData.prbmVersion, 2);
assert.deepEqual(geometryV2.groups, [{materialIndex: 7, materialFlags: 0x19, start: 0, count: 3}]);
