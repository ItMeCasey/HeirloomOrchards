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

/** The few calls that differ between Minecraft 26.1.2 and 26.2 and the other versions. */
final class Game {
    private Game() {
    }

    /** Fuel and compost values are data maps on these versions. */
    static Item.Properties wooden(String type, Item.Properties properties) {
        return properties;
    }

    /** A sign's item. */
    static Item.Properties sign(Item.Properties properties) {
        return properties.stacksTo(16);
    }

    static Item.Properties boat(Item.Properties properties) {
        return properties.stacksTo(1);
    }

    static Block leaves(BlockBehaviour.Properties properties) {
        return new UntintedParticleLeavesBlock(0.0F, ParticleTypes.CHERRY_LEAVES, properties);
    }

    static SoundEvent axeStrip() {
        return SoundEvents.AXE_STRIP;
    }

    static void rotate(PoseStack pose, Axis axis, float degrees) {
        pose.mulPose(axis.rotationDegrees(degrees));
    }

    static void registerWorldgen() {
        BarelyCoreRegistrations.register(ModInfo.ID, Registries.FEATURE, "wild_tree", name -> new WildTreeType());
        BarelyCoreRegistrations.register(ModInfo.ID, Registries.LOOT_NUMBER_PROVIDER_TYPE, "config", name -> TraderNumber.CODEC);
    }
}
