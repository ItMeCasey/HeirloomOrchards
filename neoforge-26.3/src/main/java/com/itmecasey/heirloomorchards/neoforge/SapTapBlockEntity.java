package com.itmecasey.heirloomorchards.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A tap's side of hoppers and pipes: empty buckets go in from the top and sides, and a full tap's sap bucket or resin comes out
 * of the bottom. A rubber tap's resin waits here while the tap still shows full; taking it empties the tap.
 */
public final class SapTapBlockEntity extends BlockEntity implements WorldlyContainer {
    static final int BUCKET = 0;
    static final int OUTPUT = 1;

    private ItemStack buckets = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;

    public SapTapBlockEntity(BlockPos pos, BlockState state) {
        super(OrchardContent.SAP_TAP.get(), pos, state);
    }

    boolean holdsSap() {
        return output.is(Content.item("maple_sap_bucket"));
    }

    private boolean resin() {
        return output.is(Content.item("rubber_resin"));
    }

    /** Whether this filling's resin was put out and has since been taken. */
    boolean resinTaken() {
        return offered && output.isEmpty();
    }

    /** The tap was emptied: resin still waiting here was that filling, so it goes too. */
    void drained() {
        offered = false;
        if (resin()) {
            output = ItemStack.EMPTY;
        }
        setChanged();
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, SapTapBlockEntity tap) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        boolean full = state.getValue(SapTapBlock.STAGE) == 2;
        String tree = full ? SapTapBlock.tree(state, level, pos) : null;
        if (tap.output.isEmpty() && "maple".equals(tree) && !tap.buckets.isEmpty()) {
            tap.buckets.shrink(1);
            tap.output = new ItemStack(Content.item("maple_sap_bucket"));
            ((SapTapBlock) state.getBlock()).emptied(server, pos, state);
            tap.setChanged();
        } else if (tap.resinTaken()) {
            ((SapTapBlock) state.getBlock()).emptied(server, pos, state);
        } else if (tap.output.isEmpty() && "rubber".equals(tree)) {
            tap.output = new ItemStack(Content.item("rubber_resin"));
            tap.offered = true;
            tap.setChanged();
        } else if (tap.resin() && !"rubber".equals(tree)) {
            // the trunk is gone
            tap.drained();
        }
    }

    /** Whether resin has been put out for the tap's current filling. */
    private boolean offered;

    /** Sends what it holds to everyone who can see it; the game sends it once a tick however often this is asked. */
    @Override
    public void setChanged() {
        super.setChanged();
        if (level instanceof ServerLevel server && !isRemoved()) {
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public int getContainerSize() {
        return 2;
    }

    @Override
    public boolean isEmpty() {
        return buckets.isEmpty() && output.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot == BUCKET ? buckets : slot == OUTPUT ? output : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack stack = getItem(slot);
        ItemStack taken = stack.isEmpty() || count <= 0 ? ItemStack.EMPTY : stack.split(count);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, Integer.MAX_VALUE);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot == BUCKET) {
            buckets = stack;
        } else if (slot == OUTPUT) {
            output = stack;
        }
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == BUCKET && stack.is(Items.BUCKET) && level != null
                && "maple".equals(SapTapBlock.tree(getBlockState(), level, worldPosition));
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return new int[] {side == Direction.DOWN ? OUTPUT : BUCKET};
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != Direction.DOWN && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN && slot == OUTPUT;
    }

    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return slot == OUTPUT;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        buckets = ItemStack.EMPTY;
        output = ItemStack.EMPTY;
    }

    /** The resin is the full tap itself, so only real buckets drop. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        Block.popResource(level, pos, buckets.copy());
        if (holdsSap()) {
            Block.popResource(level, pos, output.copy());
        }
        clearContent();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        buckets = input.read("buckets", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.output = input.read("output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        offered = input.getBooleanOr("offered", false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("buckets", ItemStack.OPTIONAL_CODEC, buckets);
        output.store("output", ItemStack.OPTIONAL_CODEC, this.output);
        output.putBoolean("offered", offered);
    }
}
