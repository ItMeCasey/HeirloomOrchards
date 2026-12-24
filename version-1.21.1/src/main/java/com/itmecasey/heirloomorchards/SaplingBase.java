package com.itmecasey.heirloomorchards;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** The plant a sapling is, with the block codec these versions ask for. */
abstract class SaplingBase extends BushBlock {
    SaplingBase(BlockBehaviour.Properties properties) {
        super(properties);
    }

    abstract OrchardSaplingBlock copy(BlockBehaviour.Properties properties);

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return simpleCodec(this::copy);
    }
}
