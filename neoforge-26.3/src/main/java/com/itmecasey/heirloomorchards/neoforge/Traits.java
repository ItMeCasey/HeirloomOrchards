package com.itmecasey.heirloomorchards.neoforge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** A tree's four traits, 1 to 5 stars, and the fruit variety a seeded sapling keeps (-1: any). */
public record Traits(int yield, int speed, int flavor, int hardiness, int variety) {
    public static final Traits WILD = new Traits(1, 1, 1, 1, -1);
    public static final Codec<Traits> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 5).fieldOf("yield").forGetter(Traits::yield),
            Codec.intRange(1, 5).fieldOf("speed").forGetter(Traits::speed),
            Codec.intRange(1, 5).fieldOf("flavor").forGetter(Traits::flavor),
            Codec.intRange(1, 5).fieldOf("hardiness").forGetter(Traits::hardiness),
            Codec.INT.optionalFieldOf("variety", -1).forGetter(Traits::variety)).apply(i, Traits::new));
    public static final StreamCodec<ByteBuf, Traits> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Traits::yield, ByteBufCodecs.VAR_INT, Traits::speed, ByteBufCodecs.VAR_INT, Traits::flavor,
            ByteBufCodecs.VAR_INT, Traits::hardiness, ByteBufCodecs.VAR_INT, Traits::variety, Traits::new);

    private boolean plain() {
        return yield == 1 && speed == 1 && flavor == 1 && hardiness == 1 && variety < 0;
    }

    /** A seed of two parents: each trait from one of them, sometimes a star better or worse. */
    public Traits cross(Traits other, RandomSource random) {
        return new Traits(inherit(yield, other.yield, random), inherit(speed, other.speed, random),
                inherit(flavor, other.flavor, random), inherit(hardiness, other.hardiness, random), variety);
    }

    private static int inherit(int a, int b, RandomSource random) {
        int stars = random.nextBoolean() ? a : b;
        double roll = random.nextDouble();
        double up = Settings.starUpChance.get();
        if (roll < up) {
            stars++;
        } else if (roll < up + Settings.starDownChance.get()) {
            stars--;
        }
        return Math.clamp(stars, 1, 5);
    }

    static Component line(String name, int stars) {
        return Component.translatable("trait.heirloomorchards." + name, "\u2605".repeat(stars) + "\u2606".repeat(5 - stars))
                .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY));
    }

    List<Component> lines() {
        return List.of(line("yield", yield), line("speed", speed), line("flavor", flavor), line("hardiness", hardiness));
    }

    /** Marks a sapling with these traits. A one star sapling of no set variety stays plain, so wild ones stack. */
    public ItemStack sapling(ItemStack stack) {
        if (!plain()) {
            stack.set(OrchardContent.TRAITS.get(), this);
            stack.set(DataComponents.LORE, new ItemLore(lines()));
        }
        return stack;
    }

    /** Marks fruit with its flavor stars, which cooking counts as the ingredient's grade. */
    public ItemStack fruit(ItemStack stack) {
        if (flavor > 1) {
            stack.set(OrchardContent.FLAVOR.get(), flavor);
            stack.set(DataComponents.LORE, new ItemLore(List.of(line("flavor", flavor))));
        }
        return stack;
    }
}
