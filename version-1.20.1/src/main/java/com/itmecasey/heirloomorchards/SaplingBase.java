package com.itmecasey.heirloomorchards;

import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** The plant a sapling is. */
abstract class SaplingBase extends BushBlock {
    SaplingBase(BlockBehaviour.Properties properties) {
        super(properties);
    }
}
