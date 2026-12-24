package com.itmecasey.heirloomorchards;

/** Small things later versions have built in. */
public final class Clamp {
    private Clamp() {
    }

    public static void consume(net.minecraft.world.item.ItemStack stack, int count, net.minecraft.world.entity.player.Player player) {
        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(count);
        }
    }

    static int of(long value, int min, int max) {
        return (int) Math.min(max, Math.max(min, value));
    }

    static float of(double value, float min, float max) {
        return (float) Math.min(max, Math.max(min, value));
    }
}
