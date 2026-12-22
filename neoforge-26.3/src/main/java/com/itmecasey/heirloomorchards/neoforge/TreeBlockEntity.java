package com.itmecasey.heirloomorchards.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What a sapling or a hanging fruit knows about its tree: the traits, which tree it grew on, when that tree grew, its rootstock
 * size and how long it stays pruned.
 */
public final class TreeBlockEntity extends BlockEntity {
    /** Rootstock sizes. */
    public static final int STANDARD = 0;
    public static final int DWARF = 1;
    public static final int GIANT = 2;
    /** A tree whose age is not known counts as one in its prime. */
    public static final long UNKNOWN = Long.MIN_VALUE;

    private Traits traits = Traits.WILD;
    private long tree;
    private long born = UNKNOWN;
    private int size = STANDARD;
    private long prunedUntil;
    private double ripening;

    public TreeBlockEntity(BlockPos pos, BlockState state) {
        super(OrchardContent.TREE.get(), pos, state);
    }

    public Traits traits() {
        return traits;
    }

    public long tree() {
        return tree;
    }

    public long born() {
        return born;
    }

    public int size() {
        return size;
    }

    public long prunedUntil() {
        return prunedUntil;
    }

    /** Days the fruit's growing now under way takes, or 0 before any. */
    public double ripening() {
        return ripening;
    }

    void ripening(double days) {
        this.ripening = days;
        setChanged();
    }

    void set(Traits traits, long tree) {
        this.traits = traits;
        this.tree = tree;
        setChanged();
    }

    public void grown(long born, int size) {
        this.born = born;
        this.size = size;
        setChanged();
    }

    public void prune(long until) {
        this.prunedUntil = until;
        setChanged();
    }

    /** Takes on another fruit's tree, age, size and pruning, as a graft does. */
    void copy(TreeBlockEntity host) {
        this.tree = host.tree;
        this.born = host.born;
        this.size = host.size;
        this.prunedUntil = host.prunedUntil;
        setChanged();
    }

    /** -1 young, 0 prime, 1 old. */
    public int age(Level level) {
        if (born == UNKNOWN) {
            return 0;
        }
        double days = (level.getGameTime() - born) / 24000.0;
        return days < Settings.youngDays.get() ? -1 : days > Settings.oldDays.get() ? 1 : 0;
    }

    static Traits traits(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TreeBlockEntity entity ? entity.traits : Traits.WILD;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        traits = input.read("traits", Traits.CODEC).orElse(Traits.WILD);
        tree = input.getLongOr("tree", 0L);
        born = input.getLongOr("born", UNKNOWN);
        size = input.getIntOr("size", STANDARD);
        prunedUntil = input.getLongOr("pruned_until", 0L);
        ripening = input.getDoubleOr("ripening", 0.0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("traits", Traits.CODEC, traits);
        output.putLong("tree", tree);
        output.putLong("born", born);
        output.putInt("size", size);
        output.putLong("pruned_until", prunedUntil);
        output.putDouble("ripening", ripening);
    }
}
