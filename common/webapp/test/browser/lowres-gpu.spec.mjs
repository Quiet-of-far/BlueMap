import {test, expect} from '@playwright/test';

test('production lowres shaders clip loaded highres without erasing terrain', async ({page}) => {
    await page.goto('/test/browser/render-repairs.html');
    await expect(page.locator('#summary')).toHaveText('All checks passed');
    await expect(page.locator('#results .pass')).toHaveCount(4);
});
