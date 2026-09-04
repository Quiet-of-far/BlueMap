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
import {pathFromCoords} from "../util/Utils";
import {AdditiveBlending, DoubleSide, Mesh, Material} from "three";
import {PRBMLoader} from "./hires/PRBMLoader";
import {RevalidatingFileLoader} from "../util/RevalidatingFileLoader";

export class TileLoader {

    /**
     * @param tilePath {string}
     * @param material {Material | Material[]}
     * @param tileSettings {{
     *      tileSize: {x: number, z: number},
     *	    scale: {x: number, z: number},
     *      translate: {x: number, z: number}
     * }}
     * @param loadBlocker {function: Promise}
     * @param revalidatedUrls {Set<string> | undefined}
     * @param dataCompression {"none"|"gzip"|"brotli"}
     */
    constructor(tilePath, material, tileSettings, loadBlocker = () => Promise.resolve(), revalidatedUrls, dataCompression = "none") {
        Object.defineProperty( this, 'isTileLoader', { value: true } );

        this.tilePath = tilePath;
        this.material = material;
        this.tileSettings = tileSettings;

        this.revalidatedUrls = revalidatedUrls;

        this.loadBlocker = loadBlocker;

        this.fileLoader = new RevalidatingFileLoader();
        this.fileLoader.setResponseType('arraybuffer');
        this.fileLoader.setRevalidatedUrls(this.revalidatedUrls);
        this.fileLoader.setDataCompression(dataCompression);
        this.dataCompression = dataCompression;

        this.bufferGeometryLoader = new PRBMLoader();
        this.materialVariants = new Map();
    }

    load = (tileX, tileZ, cancelCheck = () => false, force = false) => {
        let tileUrl = this.tilePath + pathFromCoords(tileX, tileZ) + '.prbm';
        if (this.dataCompression === "gzip") tileUrl += '.gz';
        if (this.dataCompression === "brotli") tileUrl += '.br';

        return new Promise((resolve, reject) => {
            if (force) this.revalidatedUrls?.delete(tileUrl);
            this.fileLoader.setRevalidatedUrls(this.revalidatedUrls);
            this.fileLoader.load(tileUrl,
                async data => {

                    await this.loadBlocker();
                    if (cancelCheck()){
                        reject({status: "cancelled"});
                        return;
                    }

                    let geometry = this.bufferGeometryLoader.parse(data);
                    let materials = this.resolveMaterials(geometry);

                    let object = new Mesh(geometry, materials);

                    let tileSize = this.tileSettings.tileSize;
                    let translate = this.tileSettings.translate;
                    let scale = this.tileSettings.scale;
                    object.position.set(tileX * tileSize.x + translate.x, 0, tileZ * tileSize.z + translate.z);
                    object.scale.set(scale.x, 1, scale.z);

                    object.userData.tileUrl = tileUrl;
                    object.userData.tileType = "hires";

                    object.updateMatrixWorld(true);

                    resolve(object);
                },
                () => {},
                reject
            );
        });
    }

    resolveMaterials(geometry) {
        const groups = geometry.userData.prbmMaterialGroups;
        if (!groups || !groups.some(group => group.materialFlags)) return this.material;

        const resolved = [];
        for (let i = 0; i < geometry.groups.length; i++) {
            const group = geometry.groups[i];
            const source = groups[i];
            const key = `${source.materialIndex}:${source.materialFlags}`;
            let variant = this.materialVariants.get(key);
            if (!variant) {
                const base = this.material[source.materialIndex];
                if (!base) continue;
                variant = base.clone();
                const flags = source.materialFlags;
                if (flags & 1) variant.side = DoubleSide;
                if (flags & 2) variant.transparent = true;
                if (flags & 4) {
                    variant.transparent = true;
                    variant.blending = AdditiveBlending;
                }
                if (flags & 16) variant.depthWrite = false;
                if (flags & 8) variant.defines = {...variant.defines, PRBM_FULLBRIGHT: 1};
                variant.needsUpdate = true;
                this.materialVariants.set(key, variant);
            }
            let index = resolved.indexOf(variant);
            if (index < 0) {
                index = resolved.length;
                resolved.push(variant);
            }
            group.materialIndex = index;
        }
        return resolved;
    }

}
