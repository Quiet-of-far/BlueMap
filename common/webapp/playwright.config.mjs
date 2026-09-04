/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
import {defineConfig, devices} from '@playwright/test';

export default defineConfig({
    testDir: './test/browser',
    fullyParallel: true,
    reporter: 'line',
    use: {baseURL: 'http://127.0.0.1:4173'},
    webServer: {
        command: 'npm run dev -- --port 4173 --strictPort',
        url: 'http://127.0.0.1:4173',
        reuseExistingServer: true
    },
    projects: [
        {name: 'chromium', use: {
            ...devices['Desktop Chrome'],
            ...(process.env.PLAYWRIGHT_SYSTEM_CHROMIUM
                ? {launchOptions: {executablePath: process.env.PLAYWRIGHT_SYSTEM_CHROMIUM}}
                : {})
        }},
        {name: 'firefox', use: {...devices['Desktop Firefox']}},
        {name: 'webkit', use: {...devices['Desktop Safari']}}
    ]
});
