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
package de.bluecolored.bluemap.entities.renderer;

import de.bluecolored.bluemap.core.map.TextureGallery;
import de.bluecolored.bluemap.core.map.hires.RenderSettings;
import de.bluecolored.bluemap.core.map.hires.TileModelView;
import de.bluecolored.bluemap.core.resources.ResourcePath;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.ResourcePack;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.entitystate.Part;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.Model;
import de.bluecolored.bluemap.core.resources.pack.resourcepack.model.TextureVariable;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.Entity;
import de.bluecolored.bluemap.core.world.block.BlockNeighborhood;
import de.bluecolored.bluemap.entities.data.EquipmentData;
import de.bluecolored.bluemap.entities.data.ItemStack;
import de.bluecolored.bluemap.entities.entity.Llama;
import de.bluecolored.bluemap.entities.entity.TraderLlama;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class LlamaRenderer extends CustomResourceModelRenderer {

    private final ResourcePath<Model>
            LLAMA_CHEST = new ResourcePath<>(Key.MINECRAFT_NAMESPACE, "entity/llama/llama_chest");

    // the base fallback model has no texture binding; default to the vanilla default (creamy)
    private static final Map<String, List<Key>> BASE_TEXTURES = Map.of("0", List.of(
            Key.minecraft("entity/llama/creamy")
    ));

    public LlamaRenderer(ResourcePack resourcePack, TextureGallery textureGallery, RenderSettings renderSettings) {
        super(resourcePack, textureGallery, renderSettings);
    }

    /**
     * Carpet textures moved from <code>entity/llama/decor</code> (pre 1.21.2) to
     * <code>entity/equipment/llama_body</code>; try both based on what the pack provides.
     */
    private static Map<String, List<Key>> carpetTextures(String color) {
        return Map.of("0", List.of(
                Key.minecraft("entity/llama/decor/" + color),
                Key.minecraft("entity/equipment/llama_body/" + color)
        ));
    }

    @Override
    public void render(Entity entity, BlockNeighborhood block, Part part, TileModelView tileModel) {
        if (!(entity instanceof Llama llama)) return;

        boolean isTraderLlama = entity instanceof TraderLlama;
        boolean isBaby = llama.getAge() < 0;

        // base model "entity/llama/color/llama_{age}_{color}"
        String baseModelPath = "entity/llama/color/llama_" + (isBaby ? "baby_" : "adult_");

        switch (llama.getVariant()) {
            case CREAMY -> baseModelPath += "creamy";
            case WHITE -> baseModelPath += "white";
            case BROWN -> baseModelPath += "brown";
            case GRAY -> baseModelPath += "gray";
        }

        Model baseModel = resolveModel(entity, baseModelPath,
                "entity/llama/color/llama_" + (isBaby ? "baby_" : "adult_") + "creamy");
        super.render(entity, block, baseModel, TintColorProvider.NO_TINT, BASE_TEXTURES, tileModel);


        // chest model (only if adult)
        if (llama.isWithChest() && !isBaby) {
            super.render(entity, block, LLAMA_CHEST.getResource(getModelProvider()), TintColorProvider.NO_TINT, tileModel);
        }


        // decoration model "entity/llama/carpet/llama_{age}_{color}"
        String carpetColor = null;

        switch (
                Optional.ofNullable(llama.getEquipment())
                        .map(EquipmentData::getBody)
                        .map(ItemStack::getId)
                        .map(Key::getFormatted)
                        .orElse("")
        ) {
            case "minecraft:black_carpet" -> carpetColor = "black";
            case "minecraft:blue_carpet" ->  carpetColor = "blue";
            case "minecraft:brown_carpet" -> carpetColor = "brown";
            case "minecraft:cyan_carpet" -> carpetColor = "cyan";
            case "minecraft:gray_carpet" -> carpetColor = "gray";
            case "minecraft:green_carpet" -> carpetColor = "green";
            case "minecraft:light_blue_carpet" -> carpetColor = "light_blue";
            case "minecraft:light_gray_carpet" -> carpetColor = "light_gray";
            case "minecraft:lime_carpet" -> carpetColor = "lime";
            case "minecraft:magenta_carpet" -> carpetColor = "magenta";
            case "minecraft:orange_carpet" -> carpetColor = "orange";
            case "minecraft:pink_carpet" -> carpetColor = "pink";
            case "minecraft:purple_carpet" -> carpetColor = "purple";
            case "minecraft:red_carpet" -> carpetColor = "red";
            case "minecraft:white_carpet" -> carpetColor = "white";
            case "minecraft:yellow_carpet" -> carpetColor = "yellow";
        }

        if (carpetColor == null && isTraderLlama) {
            // trader llama without carpet uses special decoration model
            carpetColor = "trader_llama";
        }

        if (carpetColor != null) {
            String decorationModelPath = "entity/llama/carpet/llama_" + (isBaby ? "baby_" : "adult_") + carpetColor;
            Model decorationModel = resolveModel(entity, decorationModelPath, null);
            Key decorationTexture = null;
            for (Key candidate : carpetTextures(carpetColor).get("0")) {
                if (getTextureGallery().contains(candidate)) {
                    decorationTexture = candidate;
                    break;
                }
            }
            if (decorationModel != null && decorationTexture != null) {
                decorationModel = new Model(Map.of(
                        "0", new TextureVariable(new ResourcePath<>(decorationTexture))
                ), decorationModel.getElements());
                super.render(entity, block, decorationModel, TintColorProvider.NO_TINT, tileModel);
            }
        }

        // apply part transform
        if (part.isTransformed())
            tileModel.transform(part.getTransformMatrix());
    }

}
