package com.itmecasey.heirloomorchards;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;

/** A number the trader's trades read from the config: the {@code price} of a sapling or the {@code uses} of its trade. */
public record TraderNumber(String value) implements NumberProvider {
    public static final MapCodec<TraderNumber> CODEC = Codec.STRING.fieldOf("number").xmap(TraderNumber::new, TraderNumber::value);

    @Override
    public MapCodec<TraderNumber> codec() {
        return CODEC;
    }

    @Override
    public float getFloat(LootContext context) {
        return value.equals("uses") ? Settings.saplingUses.get() : Settings.saplingPrice.get();
    }
}
