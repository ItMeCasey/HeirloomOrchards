package com.itmecasey.heirloomorchards.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A cinnamon trunk gives its bark when an axe strips it. The axe then does the stripping as usual. */
public final class CinnamonLogBlock extends RotatedPillarBlock {
    public CinnamonLogBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.is(ItemTags.AXES) && level instanceof ServerLevel server) {
            popResource(server, pos, new ItemStack(Content.item("cinnamon_bark")));
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
}
