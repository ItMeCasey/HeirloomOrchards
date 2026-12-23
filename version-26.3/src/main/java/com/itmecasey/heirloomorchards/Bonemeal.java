package com.itmecasey.heirloomorchards;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Bone meal, whose methods take different arguments from version to version. */
interface Bonemeal extends BonemealableBlock {
    boolean canBonemeal(LevelReader level, BlockPos pos, BlockState state);

    boolean bonemealWorks(Level level, RandomSource random, BlockPos pos, BlockState state);

    void bonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state);

    @Override
    default boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return canBonemeal(level, pos, state);
    }

    @Override
    default boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return bonemealWorks(level, random, pos, state);
    }

    @Override
    default void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        bonemeal(level, random, pos, state);
    }
}
