package com.itmecasey.heirloomorchards.neoforge;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** A sapling that grows like a vanilla one: in light, on random ticks, hurried by bone meal. The long wait is the fruit's. */
public final class OrchardSaplingBlock extends VegetationBlock implements BonemealableBlock, EntityBlock {
    public static final IntegerProperty STAGE = BlockStateProperties.STAGE;
    public final Species species;

    public OrchardSaplingBlock(Species species, Properties properties) {
        super(properties);
        this.species = species;
        registerDefaultState(defaultBlockState().setValue(STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.isAreaLoaded(pos, 1) && level.getMaxLocalRawBrightness(pos.above()) >= 9
                && random.nextDouble() * Settings.saplingChance.get() * Settings.speedFactor(TreeBlockEntity.traits(level, pos)) < 1) {
            advance(level, pos, state, random);
        }
    }

    /** One step, as vanilla saplings take two to become a tree. A tree with no room stays a sapling and tries again. */
    private void advance(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (state.getValue(STAGE) == 0) {
            level.setBlock(pos, state.setValue(STAGE, 1), 260);
        } else {
            Growth.grow(species, level, pos, random);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TreeBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof TreeBlockEntity entity) {
            entity.set(stack.getOrDefault(OrchardContent.TRAITS.get(), Traits.WILD), pos.asLong());
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof TreeBlockEntity entity) {
            drops.forEach(entity.traits()::sapling);
        }
        return drops;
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
        advance(level, pos, state, random);
    }
}
