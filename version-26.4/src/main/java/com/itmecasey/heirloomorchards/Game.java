package com.itmecasey.heirloomorchards;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import java.util.Optional;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** The few calls that differ between Minecraft 26.4 and the other versions. */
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

    static BlockSetType woodSet() {
        return BlockSetType.DEFAULT_WOOD;
    }

    static WoodType woodType(String name) {
        return new WoodType(name, BlockSetType.DEFAULT_WOOD);
    }

    static BlockBehaviour.Properties wood(BlockBehaviour.Properties properties) {
        return properties.sound(BlockSoundSets.WOOD);
    }

    static BlockBehaviour.Properties grass(BlockBehaviour.Properties properties) {
        return properties.sound(BlockSoundSets.GRASS);
    }

    static SoundEvent woodPlace() {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("block.wood.place"));
    }

    /** A sign's item. */
    static Item.Properties sign(Item.Properties properties) {
        return properties.stacksTo(16).signText();
    }

    static <T extends AbstractBoat> Item boat(EntityType<T> type, Item.Properties properties) {
        return new BoatItem(properties.stacksTo(1).cookingFuel(ContextIntProviders.COOKING_TIME_BOATS).spawns(type));
    }

    /** What a piston or running water does to it, as to vanilla's leaves and buttons. */
    static final net.minecraft.world.level.material.PushReaction BREAKS = net.minecraft.world.level.material.PushReaction.POPPED;

    static Block leaves(BlockBehaviour.Properties properties) {
        // as vanilla's leaves: no smothering, no blocked view, no redstone through them
        properties.isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos, box) -> false)
                .isRedstoneConductor((state, level, pos) -> false).pushReaction(BREAKS);
        return new UntintedParticleLeavesBlock(0.0F, ParticleTypes.CHERRY_LEAVES, Optional.empty(), properties);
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
