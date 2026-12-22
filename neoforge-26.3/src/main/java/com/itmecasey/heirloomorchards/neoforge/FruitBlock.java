package com.itmecasey.heirloomorchards.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Fruit hanging under leaves, or the banana plant holding its bunch. Stage 0 ripens after a while; right clicking stage 1 picks
 * it and the ripening starts over.
 */
public final class FruitBlock extends Block implements BonemealableBlock {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 1);
    private static final VoxelShape HANGING = Block.column(8.0, 4.0, 16.0);
    private static final VoxelShape PLANT = Block.column(8.0, 0.0, 16.0);
    public final Species species;
    public final Species.Fruit fruit;

    public FruitBlock(Species species, Species.Fruit fruit, Properties properties) {
        super(properties);
        this.species = species;
        this.fruit = fruit;
        registerDefaultState(defaultBlockState().setValue(STAGE, 0));
    }

    private boolean plant() {
        return species.shape == Species.Shape.BANANA;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return plant() ? PLANT : HANGING;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return plant() ? level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.SUPPORTS_VEGETATION)
                : level.getBlockState(pos.above()).getBlock() instanceof LeavesBlock;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (side == (plant() ? Direction.DOWN : Direction.UP) && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, side, neighbourPos, neighbour, random);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide() && !oldState.is(this) && state.getValue(STAGE) == 0) {
            level.scheduleTick(pos, this, Settings.ripenTicks(Settings.firstRipenDays.get(), species, level, pos));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) == 0) {
            level.setBlock(pos, state.setValue(STAGE, 1), 3);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(STAGE) == 0) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            pick(server, pos, state);
        }
        return InteractionResult.SUCCESS;
    }

    /** Drops the ripe fruit and starts it growing back. */
    public void pick(ServerLevel level, BlockPos pos, BlockState state) {
        popResource(level, pos, new ItemStack(Content.item(fruit.item()), Settings.fruitPerPick.get()));
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.getRandom().nextFloat() * 0.4F);
        level.setBlock(pos, state.setValue(STAGE, 0), 3);
        level.scheduleTick(pos, this, Settings.ripenTicks(Settings.regrowDays.get(), species, level, pos));
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return state.getValue(STAGE) == 0;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        level.setBlock(pos, state.setValue(STAGE, 1), 3);
    }
}
