package com.itmecasey.heirloomorchards;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The fruit press and the drying rack. Neither has a screen: items go in and come out by hand, hopper or pipe, and the block's
 * look says how far it is. The press shows empty, loaded and pressing; the rack empty, fresh and dried.
 */
public final class StationBlock extends Block implements EntityBlock {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2);
    private final boolean press;

    public StationBlock(boolean press, Properties properties) {
        super(properties);
        this.press = press;
        registerDefaultState(defaultBlockState().setValue(STAGE, 0));
    }

    public boolean press() {
        return press;
    }

    @Override
    public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ModelShapes.outline(state);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StationBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != OrchardContent.STATION.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<StationBlockEntity>) StationBlockEntity::serverTick;
    }

    private InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        boolean fits = !stack.isEmpty() && Processes.of(level, press).stream()
                .anyMatch(r -> r.ingredient().test(stack) || r.container().map(c -> c.test(stack)).orElse(false));
        if (!fits) {
            return null;
        }
        if (level.getBlockEntity(pos) instanceof StationBlockEntity station && level instanceof ServerLevel server) {
            return station.put(server, player, stack) ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    private InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof StationBlockEntity station && level instanceof ServerLevel server) {
            return station.take(server, player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        return state.getValue(STAGE) == 0 ? InteractionResult.PASS : InteractionResult.SUCCESS;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof StationBlockEntity station) {
            station.tick(level);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof SyncedBlockEntity entity) {
            entity.preRemoveSideEffects(pos, state);
        }
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        InteractionResult result = useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit);
        if (result != null) {
            return result;
        }
        return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
    }
}
