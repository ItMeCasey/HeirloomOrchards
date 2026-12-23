package com.itmecasey.heirloomorchards;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** The few calls that differ between Minecraft 26.3 and the other versions. */
final class Game {
    private Game() {
    }

    /** Wood burns in a furnace as vanilla wood does. */
    static Item.Properties wooden(String type, Item.Properties properties) {
        var time = switch (type) {
            case "pillar", "cube", "stairs", "fence", "fence_gate" -> ContextIntProviders.COOKING_TIME_WOOD_BLOCKS;
            case "slab" -> ContextIntProviders.COOKING_TIME_WOOD_SLABS;
            case "button", "sapling" -> ContextIntProviders.COOKING_TIME_DRY_PLANTS;
            case "hanging_sign" -> ContextIntProviders.COOKING_TIME_HANGING_SIGNS;
            case "sign", "door", "trapdoor", "pressure_plate" -> ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE;
            default -> null;
        };
        if (type.equals("sapling") || type.equals("leaves")) {
            properties = properties.compostable(ContextIntProviders.COMPOSTABLE_LOW);
        }
        return time == null ? properties : properties.cookingFuel(time);
    }

    /** A sign's item. */
    static Item.Properties sign(Item.Properties properties) {
        return properties.stacksTo(16).signText();
    }

    static Item.Properties boat(Item.Properties properties) {
        return properties.stacksTo(1).cookingFuel(ContextIntProviders.COOKING_TIME_BOATS);
    }

    static Block leaves(BlockBehaviour.Properties properties) {
        return new UntintedParticleLeavesBlock(0.0F, ParticleTypes.CHERRY_LEAVES, AmbientLeavesBlockSoundPlayer.noAmbientSound(), properties);
    }

    static SoundEvent axeStrip() {
        return SoundEvents.AXE_STRIP.value();
    }

    static void rotate(PoseStack pose, Axis axis, float degrees) {
        pose.rotateDegrees(axis, degrees);
    }

    static void registerWorldgen() {
        BarelyCoreRegistrations.register(ModInfo.ID, Registries.FEATURE_TYPE, "wild_tree", name -> WildTreeFeature.CODEC);
        BarelyCoreRegistrations.register(ModInfo.ID, Registries.CONTEXT_INT_PROVIDER_TYPE, "config", name -> TraderNumber.CODEC);
    }
}
