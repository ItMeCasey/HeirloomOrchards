package com.itmecasey.heirloomorchards;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/** The few calls that differ between Minecraft 1.21.1 and the other versions. */
final class Game {
    private Game() {
    }

    /** Fuel and compost values are data maps here. */
    static Item.Properties wooden(String type, Item.Properties properties) {
        return properties;
    }

    static BlockSetType woodSet() {
        return BlockSetType.OAK;
    }

    static WoodType woodType(String name) {
        return LoaderWood.register(name, BlockSetType.OAK);
    }

    static BlockBehaviour.Properties wood(BlockBehaviour.Properties properties) {
        return properties.sound(SoundType.WOOD);
    }

    static BlockBehaviour.Properties grass(BlockBehaviour.Properties properties) {
        return properties.sound(SoundType.GRASS);
    }

    static SoundEvent woodPlace() {
        return SoundEvents.WOOD_PLACE;
    }

    /** What a piston or running water does to it, as to vanilla's leaves and buttons. */
    static final net.minecraft.world.level.material.PushReaction BREAKS = net.minecraft.world.level.material.PushReaction.DESTROY;

    static Block leaves(BlockBehaviour.Properties properties) {
        // as vanilla's leaves: no smothering, no blocked view, no redstone through them
        properties.isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)
                .isRedstoneConductor((state, level, pos) -> false).pushReaction(BREAKS);
        return new LeavesBlock(properties);
    }

    static SoundEvent axeStrip() {
        return SoundEvents.AXE_STRIP;
    }

    static void rotate(PoseStack pose, Axis axis, float degrees) {
        pose.mulPose(axis.rotationDegrees(degrees));
    }

    static void registerWorldgen() {
        BarelyCoreRegistrations.register(ModInfo.ID, Registries.FEATURE, "wild_tree", name -> new WildTreeType());
    }
}
