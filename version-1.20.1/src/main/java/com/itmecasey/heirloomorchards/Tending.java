package com.itmecasey.heirloomorchards;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.event.BarelyCorePermissions;
import com.itmecasey.heirloomorchards.ModInfo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Looking after a grown tree: pruning shears on a trunk prune it for better picking and on leaves clip them away to shape it,
 * and a sneaking empty hand shakes the ripe fruit down from the trunk.
 */
public final class Tending {
    private Tending() {
    }

    static void register() {
        BarelyCoreEvents.rightClickBlock((player, level, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !player.mayBuild()) {
                return InteractionResult.PASS;
            }
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            ItemStack stack = player.getItemInHand(hand);
            boolean shears = stack.is(Content.item("pruning_shears"));
            if (shears && orchard(state, "_leaves")) {
                if (level instanceof ServerLevel server && BarelyCorePermissions.mayBreak(player, pos)) {
                    clip(server, pos);
                    wear(player, stack);
                }
                return InteractionResult.SUCCESS;
            }
            boolean trunk = orchard(state, "_log") && !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().startsWith("stripped_");
            if (trunk && shears) {
                if (level instanceof ServerLevel server && BarelyCorePermissions.mayUse(player, pos) && prune(server, pos)) {
                    wear(player, stack);
                }
                return InteractionResult.SUCCESS;
            }
            if (trunk && stack.isEmpty() && player.isShiftKeyDown()) {
                if (level instanceof ServerLevel server && BarelyCorePermissions.mayUse(player, pos)) {
                    shake(server, pos);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
    }

    private static boolean orchard(BlockState state, String suffix) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals(ModInfo.ID) && id.getPath().endsWith(suffix);
    }

    private static void wear(Player player, ItemStack stack) {
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
    }

    /** Clips one leaf block away, picking any ripe fruit that hung from it. */
    public static void clip(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockState(pos).getBlock() instanceof LeavesBlock)) {
            return;
        }
        BlockState below = level.getBlockState(pos.below());
        if (below.getBlock() instanceof FruitBlock fruit && below.getValue(FruitBlock.STAGE) == FruitBlock.RIPE) {
            fruit.pick(level, pos.below(), below);
        }
        level.removeBlock(pos, false);
        level.playSound(null, pos, Sounds.PRUNE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    /** The fruit of the tree whose trunk this is, or nothing when it bears none. */
    public static List<BlockPos> fruitOf(ServerLevel level, BlockPos log) {
        long tree = 0;
        double nearest = 3;
        List<BlockPos> near = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(log.offset(-8, -10, -8), log.offset(8, 18, 8))) {
            if (level.getBlockState(at).getBlock() instanceof FruitBlock && level.getBlockEntity(at) instanceof TreeBlockEntity entity) {
                BlockPos base = BlockPos.of(entity.tree());
                double flat = Math.sqrt(Math.pow(base.getX() - log.getX(), 2) + Math.pow(base.getZ() - log.getZ(), 2));
                if (base.getY() <= log.getY() && flat < nearest) {
                    nearest = flat;
                    tree = entity.tree();
                }
                near.add(at.immutable());
            }
        }
        long found = tree;
        if (nearest >= 3) {
            return List.of();
        }
        near.removeIf(at -> ((TreeBlockEntity) level.getBlockEntity(at)).tree() != found);
        return near;
    }

    /** Prunes a tree: for a while its picking gives more. False when it bears no fruit. */
    public static boolean prune(ServerLevel level, BlockPos log) {
        List<BlockPos> fruit = fruitOf(level, log);
        long until = level.getGameTime() + Settings.ticks(Settings.pruneDays.get());
        for (BlockPos at : fruit) {
            ((TreeBlockEntity) level.getBlockEntity(at)).prune(until);
        }
        if (!fruit.isEmpty()) {
            level.playSound(null, log, Sounds.PRUNE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return !fruit.isEmpty();
    }

    /** Shakes a tree: every ripe fruit drops. Returns how many. */
    public static int shake(ServerLevel level, BlockPos log) {
        int dropped = 0;
        for (BlockPos at : fruitOf(level, log)) {
            BlockState state = level.getBlockState(at);
            if (state.getValue(FruitBlock.STAGE) == FruitBlock.RIPE) {
                ((FruitBlock) state.getBlock()).pick(level, at, state);
                dropped++;
            }
        }
        level.playSound(null, log, Sounds.SHAKE_TREE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        if (dropped > 0) {
            Visuals.shaken(level, log);
        }
        return dropped;
    }
}
