/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
import {test, expect} from '@playwright/test';

test('loads PRBM v1 and v2 material groups', async ({page}) => {
    await page.goto('/');
    const result = await page.evaluate(async () => {
        const {PRBMLoader} = await import('/src/js/map/hires/PRBMLoader.js');
        function fixture(version, flags) {
            const size = version === 1 ? 80 : 84;
            const bytes = new Uint8Array(size);
            const view = new DataView(bytes.buffer);
            bytes[0] = version;
            bytes[1] = 0x80 | 1;
            bytes.set([3, 0, 0], 2);
            bytes.set([3, 0, 0], 5);
            let offset = 8;
            bytes.set(new TextEncoder().encode('position\0'), offset);
            offset = 17;
            bytes[offset++] = 0x21;
            offset = 20;
            for (let i = 0; i < 9; i++) { view.setFloat32(offset, i, true); offset += 4; }
            view.setUint16(offset, 0, true); offset += 2;
            view.setUint16(offset, 1, true); offset += 2;
            view.setUint16(offset, 2, true);
            offset = 64;
            view.setInt32(offset, 7, true); offset += 4;
            if (version === 2) { view.setInt32(offset, flags, true); offset += 4; }
            view.setInt32(offset, 0, true); offset += 4;
            view.setInt32(offset, 3, true); offset += 4;
            view.setInt32(offset, -1, true);
            return bytes.buffer;
        }
        const loader = new PRBMLoader();
        const v1 = loader.parse(fixture(1, 0));
        const v2 = loader.parse(fixture(2, 0x19));
        return {
            v1: v1.userData.prbmVersion,
            v1Flags: v1.groups[0].materialFlags,
            v2: v2.userData.prbmVersion,
            v2Flags: v2.groups[0].materialFlags,
            indices: v2.index.count
        };
    });
    expect(result).toEqual({v1: 1, v1Flags: 0, v2: 2, v2Flags: 0x19, indices: 3});
});
