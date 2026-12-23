package com.itmecasey.heirloomorchards;

import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** The plant a sapling is, which some versions ask more of than others. */
abstract class SaplingBase extends VegetationBlock {
    SaplingBase(BlockBehaviour.Properties properties) {
        super(properties);
    }
}
