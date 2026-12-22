package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.arceffects.api.ArcEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Arc Effects in place of our particles. Only loaded once Arc Effects is known to be installed. */
final class ArcVisuals {
    private ArcVisuals() {
    }

    static boolean play(ServerLevel level, BlockPos pos, String preset, int color, double height) {
        try {
            ArcEffects.preset(preset).color(color).radius(0.6F).intensity(0.6F)
                    .at(new Vec3(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5)).play(level);
            return true;
        } catch (RuntimeException | LinkageError e) {
            System.out.println("[heirloomorchards] Arc Effects could not play " + preset + ": " + e);
            return false;
        }
    }
}
