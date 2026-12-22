package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** The little effects of our own blocks: vanilla particles, or Arc Effects when it is installed and the config allows it. */
final class Visuals {
    private Visuals() {
    }

    private static boolean arc() {
        return Settings.arcEffects.get() && BarelyCoreMods.isLoaded("arceffects");
    }

    static void pressing(ServerLevel level, BlockPos pos, ItemStack fruit) {
        show(level, pos, "burst", 0xE0803C, new ItemParticleOption(ParticleTypes.ITEM, fruit.getItem()), 0.6, 12);
    }

    static void dried(ServerLevel level, BlockPos pos) {
        show(level, pos, "pulse", 0xF0D080, ParticleTypes.WAX_ON, 0.7, 6);
    }

    static void tapped(ServerLevel level, BlockPos pos) {
        show(level, pos, "pulse", 0xC87C14, ParticleTypes.FALLING_HONEY, 0.6, 6);
    }

    static void shaken(ServerLevel level, BlockPos pos) {
        show(level, pos, "burst", 0x6AA84F, ParticleTypes.COMPOSTER, 3.0, 20);
    }

    private static void show(ServerLevel level, BlockPos pos, String preset, int color, ParticleOptions vanilla, double height, int count) {
        if (!Settings.particles.get()) {
            return;
        }
        if (arc() && ArcVisuals.play(level, pos, preset, color, height)) {
            return;
        }
        level.sendParticles(vanilla, pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5, count, 0.25, 0.2, 0.25, 0.02);
    }
}
