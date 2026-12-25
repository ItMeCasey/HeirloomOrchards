package com.itmecasey.heirloomorchards;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The stem under a banana plant's crown. It stands on soil or more stem and needs the plant above it, so breaking any part takes
 * the whole plant down. Using it picks the bunch at the top, which may be out of reach.
 */
public final class BananaStemBlock extends Block {
    public BananaStemBlock(Properties properties) {
        super(properties);
    }

    static boolean standsOn(BlockState below) {
        return below.is(BlockTags.DIRT) || below.getBlock() instanceof BananaStemBlock;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ModelShapes.outline(state);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return standsOn(level.getBlockState(pos.below()));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos,
            BlockPos neighbourPos) {
        boolean unrooted = side == Direction.DOWN && !canSurvive(state, level, pos);
        boolean headless = side == Direction.UP && !(neighbour.getBlock() instanceof BananaStemBlock)
                && !(neighbour.getBlock() instanceof FruitBlock);
        return unrooted || headless ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    /** Picking the block gives what a whole plant grows from; the plant itself has no item. */
    @SuppressWarnings({"deprecation", "removal"}) // Forge and NeoForge mark it; Fabric has no other
    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(Content.item("banana_sapling"));
    }

    private InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos top = pos.above();
        while (level.getBlockState(top).getBlock() == this) {
            top = top.above();
        }
        BlockState crown = level.getBlockState(top);
        if (!(crown.getBlock() instanceof FruitBlock fruit) || crown.getValue(FruitBlock.STAGE) < FruitBlock.RIPE) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            fruit.pick(server, top, crown);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
    }
}
