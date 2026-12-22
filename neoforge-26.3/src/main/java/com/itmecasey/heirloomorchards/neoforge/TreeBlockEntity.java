package com.itmecasey.heirloomorchards.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What a sapling or a hanging fruit knows about its tree: the traits, and which tree it grew on, for pollination. */
public final class TreeBlockEntity extends BlockEntity {
    private Traits traits = Traits.WILD;
    private long tree;

    public TreeBlockEntity(BlockPos pos, BlockState state) {
        super(OrchardContent.TREE.get(), pos, state);
    }

    public Traits traits() {
        return traits;
    }

    public long tree() {
        return tree;
    }

    void set(Traits traits, long tree) {
        this.traits = traits;
        this.tree = tree;
        setChanged();
    }

    static Traits traits(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TreeBlockEntity entity ? entity.traits : Traits.WILD;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        traits = input.read("traits", Traits.CODEC).orElse(Traits.WILD);
        tree = input.getLongOr("tree", 0L);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("traits", Traits.CODEC, traits);
        output.putLong("tree", tree);
    }
}
