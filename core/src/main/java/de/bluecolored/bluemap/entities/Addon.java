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
package de.bluecolored.bluemap.entities;

import de.bluecolored.bluemap.core.map.hires.entity.EntityRendererType;
import de.bluecolored.bluemap.core.map.hires.entity.special.BlockDisplayRenderer;
import de.bluecolored.bluemap.core.map.hires.entity.special.ItemDisplayRenderer;
import de.bluecolored.bluemap.core.map.hires.entity.special.ItemFrameRenderer;
import de.bluecolored.bluemap.core.map.hires.entity.special.PaintingRenderer;
import de.bluecolored.bluemap.core.map.hires.entity.special.TextDisplayRenderer;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.mca.entity.EntityType;
import de.bluecolored.bluemap.core.world.mca.entity.BlockDisplayEntity;
import de.bluecolored.bluemap.core.world.mca.entity.ItemDisplayEntity;
import de.bluecolored.bluemap.core.world.mca.entity.ItemFrameEntity;
import de.bluecolored.bluemap.core.world.mca.entity.PaintingEntity;
import de.bluecolored.bluemap.core.world.mca.entity.TextDisplayEntity;
import de.bluecolored.bluemap.entities.entity.*;
import de.bluecolored.bluemap.entities.renderer.*;

import java.util.logging.Logger;

@SuppressWarnings("unused")
public class Addon implements Runnable {

    public static Logger LOGGER = Logger.getLogger("BlueMap Entities Addon");
    private static boolean registered;

    /**
     * Registers the bundled vanilla entity implementations exactly once.
     *
     * @return always {@code true}; suitable for use from a static initializer
     */
    public static synchronized boolean register() {
        if (!registered) {
            registered = true;
            new Addon().run();
        }
        return true;
    }

    @Override
    public void run() {
        String[] generatedVanillaMobs = {
                "blaze", "cave_spider", "creeper", "elder_guardian", "ender_dragon", "enderman",
                "endermite", "evoker", "ghast", "giant", "goat", "hoglin", "illusioner",
                "magma_cube", "mooshroom", "panda", "parrot", "phantom", "piglin", "piglin_brute",
                "pillager", "polar_bear", "rabbit", "ravager", "shulker", "silverfish", "slime",
                "sniffer", "spider", "strider", "turtle", "vindicator", "warden", "witch", "wither",
                "wolf", "zoglin", "zombified_piglin"
        };
        for (String id : generatedVanillaMobs) {
            EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft(id), VanillaMob.class));
        }
        // These already have hand-authored resource models; registering the
        // tolerant state carrier still preserves their common age/variant NBT.
        String[] modeledVanillaMobs = {
                "allay", "bat", "breeze", "cod", "guardian", "iron_golem",
                "pufferfish", "salmon", "tadpole", "vex"
        };
        for (String id : modeledVanillaMobs) {
            EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft(id), VanillaMob.class));
        }
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("llama"), Llama.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("trader_llama"), TraderLlama.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("bee"), Bee.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("cat"), Cat.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("ocelot"), Ocelot.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("chicken"), AgeVariantEntity.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("fox"), Fox.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("pig"), Pig.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("tropical_fish"), TropicalFish.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("zombie"), VanillaMob.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("husk"), VanillaMob.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("drowned"), VanillaMob.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("cow"), AgeVariantEntity.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("sheep"), Sheep.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("skeleton"), VanillaMob.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("wither_skeleton"), VanillaMob.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("stray"), VanillaMob.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("bogged"), VanillaMob.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("parched"), Parched.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("dolphin"), VanillaMob.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("squid"), Squid.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("glow_squid"), GlowSquid.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("horse"), Horse.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("zombie_horse"), ZombieHorse.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("skeleton_horse"), SkeletonHorse.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("donkey"), Donkey.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("mule"), Mule.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("armadillo"), Armadillo.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("snow_golem"), SnowGolem.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("axolotl"), Axolotl.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("camel"), Camel.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("camel_husk"), CamelHusk.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("copper_golem"), CopperGolem.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("frog"), AgeVariantEntity.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("villager"), Villager.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("wandering_trader"), Villager.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("zombie_villager"), ZombieVillager.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("block_display"), BlockDisplayEntity.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("item_display"), ItemDisplayEntity.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("text_display"), TextDisplayEntity.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("item_frame"), ItemFrameEntity.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("glow_item_frame"), ItemFrameEntity.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("painting"), PaintingEntity.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("armor_stand"), ArmorStand.class));
        EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft("item"), DroppedItem.class));
        String[] staticItems = {
                "arrow", "spectral_arrow", "trident", "snowball", "egg", "ender_pearl",
                "eye_of_ender", "fireball", "small_fireball", "dragon_fireball",
                "wind_charge", "breeze_wind_charge", "potion", "experience_bottle",
                "wither_skull", "llama_spit", "shulker_bullet", "firework_rocket"
        };
        for (String id : staticItems)
            EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft(id), DroppedItem.class));
        String[] staticVehicles = {
                "minecart", "chest_minecart", "furnace_minecart", "tnt_minecart",
                "hopper_minecart", "spawner_minecart", "command_block_minecart",
                "end_crystal", "boat", "chest_boat",
                "oak_boat", "oak_chest_boat", "spruce_boat", "spruce_chest_boat",
                "birch_boat", "birch_chest_boat", "jungle_boat", "jungle_chest_boat",
                "acacia_boat", "acacia_chest_boat", "dark_oak_boat", "dark_oak_chest_boat",
                "mangrove_boat", "mangrove_chest_boat", "cherry_boat", "cherry_chest_boat",
                "bamboo_raft", "bamboo_chest_raft"
        };
        for (String id : staticVehicles)
            EntityType.REGISTRY.register(new EntityType.Impl(Key.minecraft(id), StaticVehicle.class));


        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("llama"), LlamaRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("trader_llama"), LlamaRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("bee"), BeeRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("cat"), CatRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("ocelot"), OcelotRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("chicken"), ChickenRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("fox"), FoxRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("pig"), PigRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("tropical_fish"), TropicalFishRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("zombie"), ZombieRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("husk"), HuskRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("drowned"), DrownedRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("cow"), CowRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("sheep"), SheepRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("skeleton"), SkeletonRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("wither_skeleton"), SkeletonRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("stray"), SkeletonRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("bogged"), SkeletonRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("parched"), SkeletonRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("dolphin"), DolphinRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("squid"), SquidRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("glow_squid"), SquidRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("horse"), HorseRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("zombie_horse"), HostileHorseRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("skeleton_horse"), HostileHorseRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("donkey"), ChestedHorseRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("mule"), ChestedHorseRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("armadillo"), ArmadilloRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("snow_golem"), SnowGolemRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("axolotl"), AxolotlRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("camel"), CamelRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("camel_husk"), CamelRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("copper_golem"), CopperGolemRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("frog"), FrogRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("villager"), VillagerRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("wandering_trader"), VillagerRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("zombie_villager"), VillagerRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("vanilla_mob"), VanillaMobRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.bluemap("block_display"), BlockDisplayRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.bluemap("item_display"), ItemDisplayRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.bluemap("text_display"), TextDisplayRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.bluemap("item_frame"), ItemFrameRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.bluemap("painting"), PaintingRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("static_vehicle"), StaticVehicleRenderer::new));
        EntityRendererType.REGISTRY.register(new EntityRendererType.Impl(Key.minecraft("dropped_item"), DroppedItemRenderer::new));
    }

}
