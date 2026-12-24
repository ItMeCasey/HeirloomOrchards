package com.itmecasey.heirloomorchards;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A tap on a maple or rubber trunk; {@code facing} points at the log. It fills in two steps. Full, a maple tap fills a bucket
 * with sap and a rubber tap gives resin.
 */
public final class SapTapBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2);

    public SapTapBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(STAGE, 0));
    }

    @Override
    public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STAGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ModelShapes.outline(state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        Direction towards = face.getAxis().isHorizontal() ? face.getOpposite() : context.getHorizontalDirection();
        return defaultBlockState().setValue(FACING, towards);
    }

    /** "maple", "rubber" or null: what the trunk behind this tap gives. */
    static String tree(BlockState state, Level level, BlockPos pos) {
        Block log = level.getBlockState(pos.relative(state.getValue(FACING))).getBlock();
        if (log == Growth.block("maple_log") || log == Growth.block("ancient_maple_log")) {
            return "maple";
        }
        return log == Growth.block("rubberwood_log") || log == Growth.block("ancient_rubberwood_log") ? "rubber" : null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SapTapBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != OrchardContent.SAP_TAP.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<SapTapBlockEntity>) SapTapBlockEntity::serverTick;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide() && !oldState.is(this)) {
            level.scheduleTick(pos, this, Settings.ticks(Settings.tapDays.get()));
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) < 2) {
            if (tree(state, level, pos) != null) {
                level.setBlock(pos, state.setValue(STAGE, state.getValue(STAGE) + 1), 3);
                level.playSound(null, pos, Sounds.SAP_DRIP.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            level.scheduleTick(pos, this, Settings.ticks(Settings.tapDays.get()));
        }
    }

    /** A tap that is still filling drips now and then. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) < 2 && random.nextInt(8) == 0 && tree(state, level, pos) != null) {
            level.playLocalSound(pos, Sounds.SAP_DRIP.get(), SoundSource.BLOCKS, 0.6F, 0.9F + random.nextFloat() * 0.2F, false);
        }
    }

    private InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(STAGE) == 2 && "maple".equals(tree(state, level, pos)) && stack.is(Items.BUCKET)) {
            if (level instanceof ServerLevel server) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Content.item("maple_sap_bucket"))));
                emptied(server, pos, state);
            }
            return InteractionResult.SUCCESS;
        }
        return null;
    }

    private InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // a sap bucket a hopper's bucket filled and nothing has taken yet
        if (level.getBlockEntity(pos) instanceof SapTapBlockEntity tap && tap.holdsSap()) {
            if (level instanceof ServerLevel) {
                ItemStack sap = tap.removeItemNoUpdate(SapTapBlockEntity.OUTPUT);
                if (!player.getInventory().add(sap)) {
                    popResource(level, pos, sap);
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (state.getValue(STAGE) == 2 && "rubber".equals(tree(state, level, pos))) {
            if (level instanceof ServerLevel server) {
                // a hopper may have just taken this filling's resin
                if (!(level.getBlockEntity(pos) instanceof SapTapBlockEntity tap && tap.resinTaken())) {
                    popResource(server, pos, new ItemStack(Content.item("rubber_resin")));
                }
                emptied(server, pos, state);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    void emptied(ServerLevel level, BlockPos pos, BlockState state) {
        level.playSound(null, pos, ("maple".equals(tree(state, level, pos)) ? Sounds.COLLECT_SAP : Sounds.COLLECT_RESIN).get(),
                SoundSource.BLOCKS, 1.0F, 1.0F);
        Visuals.tapped(level, pos);
        level.setBlock(pos, state.setValue(STAGE, 0), 3);
        if (level.getBlockEntity(pos) instanceof SapTapBlockEntity tap) {
            tap.drained();
        }
        level.scheduleTick(pos, this, Settings.ticks(Settings.tapDays.get()));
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
