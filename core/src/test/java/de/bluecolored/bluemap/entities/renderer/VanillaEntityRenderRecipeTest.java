/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 */
package de.bluecolored.bluemap.entities.renderer;

import de.bluecolored.bluemap.entities.entity.VanillaMob;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VanillaEntityRenderRecipeTest {
    @Test
    void retainsSourceRendererScaleConstants() {
        VanillaEntityRenderRecipe recipe = VanillaEntityRenderRecipe.forVersion("1.21.1");
        VanillaMob mob = new VanillaMob();
        assertEquals("1.21.1", recipe.version());
        assertEquals(2f, recipe.scale("wither", mob));
        assertEquals(2.35f, recipe.scale("elder_guardian", mob));
        assertEquals(1f, recipe.scale("slime", mob));
    }
}
