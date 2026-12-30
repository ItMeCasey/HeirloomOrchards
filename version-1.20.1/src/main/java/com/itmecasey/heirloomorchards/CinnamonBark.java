package com.itmecasey.heirloomorchards;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * A cinnamon trunk gives its bark when an axe strips it. Core's stripping takes the click before the block sees it, so
 * this listens for the same click, gives the bark and passes it on. It must be registered before the strippable logs.
 */
final class CinnamonBark {
    private CinnamonBark() {
    }

    static void register() {
        BarelyCoreEvents.rightClickBlock((player, level, hand, hit) -> {
            BlockPos pos = hit.getBlockPos();
            Block log = level.getBlockState(pos).getBlock();
            if (level instanceof ServerLevel server && !player.isSpectator() && player.mayBuild()
                    && (log == Growth.block("cinnamon_log") || log == Growth.block("ancient_cinnamon_log"))
                    && player.getItemInHand(hand).is(ItemTags.AXES)
                    && com.itmecasey.barelycore.api.event.BarelyCorePermissions.mayBreak(player, pos)) {
                Block.popResource(server, pos, new ItemStack(Content.item("cinnamon_bark")));
            }
            return InteractionResult.PASS;
        });
    }
}
