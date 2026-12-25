package com.itmecasey.heirloomorchards;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import com.itmecasey.heirloomorchards.ModInfo;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Turns a sapling into its tree: trunk, leaves placed outward from the wood so none decay, and fruit hung under the leaves. */
public final class Growth {
    private static final int FLAGS = 3;

    private Growth() {
    }

    static Block block(String path) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("heirloomorchards", path));
    }

    /** How a tree starts out. A wild tree comes with ripe fruit; an ancient one also has a gnarled foot. */
    public record Start(Traits traits, int size, long born, boolean wild, boolean ancient) {
        /** A tree that grew from a sapling just now. */
        public static Start now(WorldGenLevel level, Traits traits, int size) {
            return new Start(traits, size, level.getLevel().getGameTime(), false, false);
        }
    }

    /** Grows the tree at the sapling's place. False, changing nothing, when there is no room. */
    public static boolean grow(Species species, ServerLevel level, BlockPos pos, RandomSource random) {
        int size = level.getBlockEntity(pos) instanceof TreeBlockEntity entity ? entity.size() : TreeBlockEntity.STANDARD;
        return grow(species, level, pos, random, Start.now(level, TreeBlockEntity.traits(level, pos), size));
    }

    public static boolean grow(Species species, ServerLevel level, BlockPos pos, RandomSource random, Traits traits) {
        return grow(species, level, pos, random, Start.now(level, traits, TreeBlockEntity.STANDARD));
    }

    public static boolean grow(Species species, WorldGenLevel level, BlockPos pos, RandomSource random, Start start) {
        boolean suited = Settings.likesClimate(species, level, pos);
        if (species.shape == Species.Shape.BANANA) {
            // a tall stem with the fruiting crown on top
            int height = Settings.bananaStemHeight.get();
            for (int y = 1; y <= height; y++) {
                if (!free(level, pos.above(y))) {
                    return false;
                }
            }
            for (int y = 0; y < height; y++) {
                level.setBlock(pos.above(y), block("banana_stem").defaultBlockState(), 2 | 16);
            }
            fruit(species, level, pos.above(height), block("banana_plant").defaultBlockState(), start, pos);
            return true;
        }
        Species.Shape shape = species.shape;
        double scale = start.size() == TreeBlockEntity.DWARF ? Settings.dwarfSize.get()
                : start.size() == TreeBlockEntity.GIANT ? Settings.giantSize.get() : 1;
        int height = Math.max(1, (int) Math.round(shape.trunk * scale));
        List<BlockPos> trunk = new ArrayList<>();
        BlockPos top = pos;
        int lean = random.nextInt(4);
        for (int y = 0; y < height; y++) {
            trunk.add(top = pos.offset(0, y, 0));
            boolean bend = shape == Species.Shape.TWISTED && y >= 2 || shape == Species.Shape.PALM && y >= 3;
            if (bend) {
                trunk.set(y, top = top.relative(Direction.from2DDataValue(lean)));
                if (y == 2 || y == 3 && shape == Species.Shape.PALM) {
                    trunk.add(pos.offset(0, y, 0));
                }
            }
        }
        for (BlockPos log : trunk) {
            if (!log.equals(pos) && !free(level, log)) {
                return false;
            }
        }
        Set<BlockPos> canopy = shape == Species.Shape.PALM ? fronds(top) : ball(pos, top, shape.radius * scale, shape.height * scale, random);
        BlockState logState = block(species.wood + "_log").defaultBlockState();
        BlockState foot = start.ancient() ? block("ancient_" + species.wood + "_log").defaultBlockState() : logState;
        trunk.forEach(log -> level.setBlock(log, log.getY() - pos.getY() < 2 ? foot : logState, FLAGS));

        // breadth first from the wood: each leaf gets its real distance, and leaves too far to live are left out
        Map<BlockPos, Integer> distance = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(trunk);
        trunk.forEach(log -> distance.put(log, 0));
        List<BlockPos> leaves = new ArrayList<>();
        while (!queue.isEmpty()) {
            BlockPos from = queue.poll();
            int next = distance.get(from) + 1;
            for (Direction side : Direction.values()) {
                BlockPos at = from.relative(side);
                if (next < LeavesBlock.DECAY_DISTANCE && !distance.containsKey(at) && canopy.contains(at) && free(level, at)) {
                    distance.put(at, next);
                    queue.add(at);
                    leaves.add(at);
                }
            }
        }
        BlockState leaf = block(species.id() + "_leaves").defaultBlockState();
        leaves.forEach(at -> level.setBlock(at, leaf.setValue(LeavesBlock.DISTANCE, distance.get(at)), 2 | 16));

        if (species.bearsFruit()) {
            hang(species, level, pos, leaves, suited, random, start);
        }
        return true;
    }

    private static void hang(Species species, WorldGenLevel level, BlockPos pos, List<BlockPos> leaves, boolean suited, RandomSource random, Start start) {
        Traits traits = start.traits();
        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos leaf : leaves) {
            BlockPos below = leaf.below();
            if (below.getY() >= pos.getY() && level.getBlockState(below).isAir()) {
                spots.add(below);
            }
        }
        int min = Settings.fruitMin.get();
        int count = min + random.nextInt(Math.max(0, Settings.fruitMax.get() - min) + 1);
        count += (int) (Settings.fruitPerYieldStar.get() * (traits.yield() - 1));
        if (start.size() != TreeBlockEntity.STANDARD) {
            count = (int) Math.round(count * (start.size() == TreeBlockEntity.DWARF ? Settings.dwarfFruit.get() : Settings.giantFruit.get()));
        }
        if (!suited) {
            count = (int) Math.round(count * (1 - (1 - Settings.wrongClimateFruit.get()) * Settings.penalty(traits)));
        }
        int variety = traits.variety() >= 0 && traits.variety() < species.fruits.length ? traits.variety() : random.nextInt(species.fruits.length);
        Species.Fruit fruit = species.fruits[variety];
        BlockState state = block("hanging_" + fruit.block()).defaultBlockState();
        for (int i = 0; i < count && !spots.isEmpty(); i++) {
            fruit(species, level, spots.remove(random.nextInt(spots.size())), state, start, pos);
        }
    }

    /** Places fruit that knows its tree. Ripening is scheduled here, after the traits are set, not by onPlace. */
    private static void fruit(Species species, WorldGenLevel level, BlockPos at, BlockState state, Start start, BlockPos tree) {
        place(level, at, start.wild() ? state.setValue(FruitBlock.STAGE, FruitBlock.RIPE) : state, FLAGS);
        if (level.getBlockEntity(at) instanceof TreeBlockEntity entity) {
            entity.set(start.traits(), tree.asLong());
            entity.grown(start.born(), start.size());
        }
        if (!start.wild()) {
            FruitBlock block = (FruitBlock) state.getBlock();
            level.scheduleTick(at, block, block.stageTicks(Settings.firstRipenDays.get(), level.getLevel(), at));
            blossom(level, at.above(), true);
        }
    }

    /** Set while fruit is placed by hand here, so its block leaves the ripening to the caller, who knows the tree. */
    /** Per thread: world generation places leaves and fruit on several at once. */
    private static final ThreadLocal<Boolean> PLACING = ThreadLocal.withInitial(() -> false);

    static boolean placing() {
        return PLACING.get();
    }

    static void place(LevelAccessor level, BlockPos at, BlockState state, int flags) {
        PLACING.set(true);
        try {
            level.setBlock(at, state, flags);
        } finally {
            PLACING.set(false);
        }
    }

    /** Shows or clears blossoms on the leaf over a fruit. */
    static void blossom(LevelAccessor level, BlockPos pos, boolean flowering) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof LeavesBlock) || flowering && !Settings.blossoms.get()) {
            return;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!id.getNamespace().equals(ModInfo.ID) || id.getPath().endsWith("_blossom_leaves") == flowering) {
            return;
        }
        String path = flowering ? id.getPath().replace("_leaves", "_blossom_leaves") : id.getPath().replace("_blossom_leaves", "_leaves");
        level.setBlock(pos, block(path).withPropertiesOf(state), 2 | 16);
    }

    private static boolean free(LevelAccessor level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        return state.isAir() || state.canBeReplaced() || state.getBlock() instanceof LeavesBlock || state.getBlock() instanceof OrchardSaplingBlock;
    }

    private static Set<BlockPos> ball(BlockPos base, BlockPos top, double radius, double tall, RandomSource random) {
        Set<BlockPos> cells = new LinkedHashSet<>();
        int r = (int) Math.ceil(radius);
        int h = (int) Math.ceil(tall);
        BlockPos center = top.above();
        for (int x = -r; x <= r; x++) {
            for (int y = -h; y <= h; y++) {
                for (int z = -r; z <= r; z++) {
                    double wide = (x * x + z * z) / ((radius + 0.4) * (radius + 0.4));
                    double d = wide + y * y / ((tall + 0.4) * (tall + 0.4));
                    BlockPos at = center.offset(x, y, z);
                    // the ragged edge: some of the outermost cells stay empty
                    if (d <= 1 && at.getY() > base.getY() && (d < 0.75 || random.nextInt(3) > 0)) {
                        cells.add(at);
                    }
                }
            }
        }
        return cells;
    }

    private static Set<BlockPos> fronds(BlockPos top) {
        Set<BlockPos> cells = new LinkedHashSet<>();
        BlockPos crown = top.above();
        cells.add(crown);
        cells.add(crown.above());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            cells.add(crown.relative(side));
            cells.add(crown.relative(side, 2));
            cells.add(crown.relative(side, 2).below());
            cells.add(crown.relative(side, 3).below());
            cells.add(crown.relative(side).relative(side.getClockWise()));
        }
        return cells;
    }
}
