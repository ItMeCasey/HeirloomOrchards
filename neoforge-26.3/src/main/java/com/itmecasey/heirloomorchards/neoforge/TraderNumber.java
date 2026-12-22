package com.itmecasey.heirloomorchards.neoforge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;

/** A number the trader's trades read from the config: the {@code price} of a sapling or the {@code uses} of its trade. */
public record TraderNumber(String value) implements ContextIntProvider {
    public static final MapCodec<TraderNumber> CODEC = Codec.STRING.fieldOf("number").xmap(TraderNumber::new, TraderNumber::value);

    @Override
    public MapCodec<TraderNumber> codec() {
        return CODEC;
    }

    @Override
    public void validate(ValidationContext context) {
    }

    @Override
    public int getIntUnsafe(LootContext context) {
        return value.equals("uses") ? Settings.saplingUses.get() : Settings.saplingPrice.get();
    }
}
