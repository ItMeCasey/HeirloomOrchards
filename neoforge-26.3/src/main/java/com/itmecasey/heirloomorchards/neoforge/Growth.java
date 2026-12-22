package com.itmecasey.heirloomorchards.neoforge;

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
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Turns a sapling into its tree: trunk, leaves placed outward from the wood so none decay, and fruit hung under the leaves. */
public final class Growth {
    private static final int FLAGS = 3;

    private Growth() {
    }

    static Block block(String path) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("heirloomorchards", path));
    }

    /** Grows the tree at the sapling's place. False, changing nothing, when there is no room. */
    public static boolean grow(Species species, ServerLevel level, BlockPos pos, RandomSource random) {
        return grow(species, level, pos, random, TreeBlockEntity.traits(level, pos));
    }

    public static boolean grow(Species species, ServerLevel level, BlockPos pos, RandomSource random, Traits traits) {
        boolean suited = Settings.likesClimate(species, level, pos);
        if (species.shape == Species.Shape.BANANA) {
            fruit(species, level, pos, block("banana_plant").defaultBlockState(), traits, pos);
            return true;
        }
        Species.Shape shape = species.shape;
        List<BlockPos> trunk = new ArrayList<>();
        BlockPos top = pos;
        int lean = random.nextInt(4);
        for (int y = 0; y < shape.trunk; y++) {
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
        Set<BlockPos> canopy = shape == Species.Shape.PALM ? fronds(top) : ball(pos, top, shape, random);
        BlockState logState = block(species.wood + "_log").defaultBlockState();
        trunk.forEach(log -> level.setBlock(log, logState, FLAGS));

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
            hang(species, level, pos, leaves, suited, random, traits);
        }
        return true;
    }

    private static void hang(Species species, ServerLevel level, BlockPos pos, List<BlockPos> leaves, boolean suited, RandomSource random, Traits traits) {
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
        if (!suited) {
            count = (int) Math.round(count * (1 - (1 - Settings.wrongClimateFruit.get()) * Settings.penalty(traits)));
        }
        int variety = traits.variety() >= 0 && traits.variety() < species.fruits.length ? traits.variety() : random.nextInt(species.fruits.length);
        Species.Fruit fruit = species.fruits[variety];
        BlockState state = block("hanging_" + fruit.block()).defaultBlockState();
        for (int i = 0; i < count && !spots.isEmpty(); i++) {
            fruit(species, level, spots.remove(random.nextInt(spots.size())), state, traits, pos);
        }
    }

    /** Places unripe fruit that knows its tree. Ripening is scheduled here, after the traits are set, not by onPlace. */
    private static void fruit(Species species, ServerLevel level, BlockPos at, BlockState state, Traits traits, BlockPos tree) {
        level.setBlock(at, state, FLAGS | Block.UPDATE_SKIP_ON_PLACE);
        if (level.getBlockEntity(at) instanceof TreeBlockEntity entity) {
            entity.set(traits, tree.asLong());
        }
        level.scheduleTick(at, state.getBlock(), Settings.ripenTicks(Settings.firstRipenDays.get(), species, traits, level, at));
    }

    private static boolean free(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        return state.isAir() || state.canBeReplaced() || state.getBlock() instanceof LeavesBlock || state.getBlock() instanceof OrchardSaplingBlock;
    }

    private static Set<BlockPos> ball(BlockPos base, BlockPos top, Species.Shape shape, RandomSource random) {
        Set<BlockPos> cells = new LinkedHashSet<>();
        int r = (int) Math.ceil(shape.radius);
        int h = (int) Math.ceil(shape.height);
        BlockPos center = top.above();
        for (int x = -r; x <= r; x++) {
            for (int y = -h; y <= h; y++) {
                for (int z = -r; z <= r; z++) {
                    double wide = (x * x + z * z) / ((shape.radius + 0.4) * (shape.radius + 0.4));
                    double d = wide + y * y / ((shape.height + 0.4) * (shape.height + 0.4));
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
