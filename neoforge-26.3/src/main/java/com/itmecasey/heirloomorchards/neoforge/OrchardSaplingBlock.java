package com.itmecasey.heirloomorchards.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A sapling that becomes its tree after the configured number of days. Bone meal hurries it, as with vanilla saplings. */
public final class OrchardSaplingBlock extends VegetationBlock implements BonemealableBlock {
    private static final int RETRY_TICKS = 1200;
    public final Species species;

    public OrchardSaplingBlock(Species species, Properties properties) {
        super(properties);
        this.species = species;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide() && !oldState.is(this)) {
            level.scheduleTick(pos, this, Settings.saplingTicks(level.getRandom()));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // raw brightness, so a sapling whose time comes at night still grows under open sky
        if (level.getRawBrightness(pos.above(), 0) < 9 || !Growth.grow(species, level, pos, random)) {
            level.scheduleTick(pos, this, RETRY_TICKS);
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return random.nextFloat() < 0.45F;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        Growth.grow(species, level, pos, random);
    }
}
