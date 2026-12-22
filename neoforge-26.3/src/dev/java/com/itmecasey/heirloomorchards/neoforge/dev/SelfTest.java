package com.itmecasey.heirloomorchards.neoforge.dev;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.config.ConfigEntry;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.neoforge.Content;
import com.itmecasey.heirloomorchards.neoforge.FruitBlock;
import com.itmecasey.heirloomorchards.neoforge.Growth;
import com.itmecasey.heirloomorchards.neoforge.Settings;
import com.itmecasey.heirloomorchards.neoforge.Species;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Headless self test: runs on a real server, prints SELFTEST lines and stops the server. Growth over time is checked with the
 * game sprinting ({@code /tick sprint}) and short configured times, and it ends on what happens in the world, not on a timer.
 */
public final class SelfTest {
    private static final int Y = 200;
    /** Game ticks after which the timed check gives up. */
    private static final int LIMIT = 20000;
    private static int failures;
    private static long started = -1;
    private static long grown = -1;
    private static long ripe = -1;
    private static long picked = -1;
    private static int leaves;
    private static final BlockPos TIMED = new BlockPos(0, Y, -48);

    private SelfTest() {
    }

    public static void install() {
        BarelyCoreEvents.serverStarted(server -> guard(server, () -> start(server)));
        BarelyCoreEvents.serverTick(server -> {
            if (started >= 0) {
                guard(server, () -> watch(server));
            }
        });
    }

    private static void guard(MinecraftServer server, Runnable step) {
        try {
            step.run();
        } catch (Throwable t) {
            t.printStackTrace();
            check("self test threw " + t, false);
            finish(server);
        }
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println("SELFTEST " + (ok ? "PASS " : "FAIL ") + name);
    }

    private static void command(MinecraftServer server, String line) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), line);
    }

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(ModInfo.ID, path));
    }

    private static void config(String name, Object value) {
        for (ConfigEntry entry : BarelyCoreConfigs.entries(ModInfo.ID)) {
            if (entry.name().endsWith(name)) {
                if (value == null) {
                    entry.set(entry.defaultValue());
                } else {
                    entry.set(value);
                }
                return;
            }
        }
        throw new IllegalStateException("no config value " + name);
    }

    private static List<BlockPos> around(ServerLevel level, BlockPos base, Class<? extends Block> type) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-6, 0, -6), base.offset(6, 14, 6))) {
            if (type.isInstance(level.getBlockState(pos).getBlock())) {
                found.add(pos.immutable());
            }
        }
        return found;
    }

    private static void start(MinecraftServer server) {
        failures = 0;
        ServerLevel level = server.overworld();
        check(Content.BLOCKS.size() + " blocks and " + Content.ITEMS.size() + " items registered",
                !Content.BLOCKS.isEmpty() && !Content.ITEMS.isEmpty());
        command(server, "forceload add -16 -64 128 48");
        for (Species species : Species.values()) {
            tree(level, species, new BlockPos(species.ordinal() % 8 * 16, Y, species.ordinal() / 8 * 16 - 16));
        }
        config("saplingChance", 1);
        config("firstRipenDays", 0.05);
        config("regrowDays", 0.05);
        level.setBlockAndUpdate(TIMED.below(), Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(TIMED, block("apple_sapling").defaultBlockState());
        // two random ticks, as a vanilla sapling needs, take it to a tree
        level.getBlockState(TIMED).randomTick(level, TIMED, level.getRandom());
        check("a sapling is still a sapling after one growth step", level.getBlockState(TIMED).is(block("apple_sapling")));
        level.getBlockState(TIMED).randomTick(level, TIMED, level.getRandom());
        started = level.getGameTime();
        command(server, "tick sprint " + LIMIT + "t");
    }

    private static void tree(ServerLevel level, Species species, BlockPos pos) {
        level.setBlockAndUpdate(pos.below(), Blocks.DIRT.defaultBlockState());
        boolean suited = Settings.likesClimate(species, level, pos);
        boolean grew = Growth.grow(species, level, pos, level.getRandom());
        List<BlockPos> leafs = around(level, pos, LeavesBlock.class);
        List<BlockPos> fruit = around(level, pos, FruitBlock.class);
        boolean ok = grew;
        String about = leafs.size() + " leaves, " + fruit.size() + " fruit" + (suited ? "" : " (wrong climate)");
        if (species == Species.BANANA) {
            ok &= fruit.size() == 1;
        } else {
            ok &= leafs.size() >= 8 && level.getBlockState(pos).is(block(speciesLog(species)))
                    && leafs.stream().allMatch(p -> level.getBlockState(p).getValue(LeavesBlock.DISTANCE) < 7);
            ok &= !species.bearsFruit() ? fruit.isEmpty() : suited ? fruit.size() >= 6 && fruit.size() <= 10
                    : fruit.size() >= 3 && fruit.size() <= 5;
        }
        check(species.id() + " grows: " + about, ok);
        for (BlockPos at : fruit) {
            BlockState state = level.getBlockState(at);
            List<net.minecraft.world.item.ItemStack> none = Block.getDrops(state, level, at, null);
            List<net.minecraft.world.item.ItemStack> one = Block.getDrops(state.setValue(FruitBlock.STAGE, 1), level, at, null);
            String wanted = ((FruitBlock) state.getBlock()).fruit.item();
            check(species.id() + " fruit drops " + wanted + " only when ripe",
                    none.isEmpty() && one.size() == 1 && one.getFirst().is(Content.item(wanted)));
            break;
        }
    }

    private static String speciesLog(Species species) {
        return switch (species) {
            case APPLE, PEAR, POMEGRANATE -> "pomewood_log";
            case PLUM, PEACH, APRICOT, CHERRY -> "stonefruit_log";
            case ORANGE, LEMON, LIME, GRAPEFRUIT -> "citrus_log";
            case WALNUT, ALMOND, HAZELNUT, PECAN, CHESTNUT, PISTACHIO -> "nutwood_log";
            case FIG, PERSIMMON, MULBERRY, OLIVE, CAROB -> "orchardwood_log";
            case AVOCADO, MANGO, CACAO, COFFEE -> "tropical_log";
            case COCONUT, DATE -> "palm_log";
            case MAPLE -> "maple_log";
            case CINNAMON -> "cinnamon_log";
            case RUBBER -> "rubberwood_log";
            case BANANA -> "banana_plant";
        };
    }

    private static void watch(MinecraftServer server) {
        ServerLevel level = server.overworld();
        long age = level.getGameTime() - started;
        List<BlockPos> fruit = around(level, TIMED, FruitBlock.class);
        if (grown < 0 && level.getBlockState(TIMED).is(block("pomewood_log"))) {
            grown = age;
            leaves = around(level, TIMED, LeavesBlock.class).size();
        }
        if (grown >= 0 && ripe < 0 && !fruit.isEmpty() && fruit.stream().allMatch(p -> level.getBlockState(p).getValue(FruitBlock.STAGE) == 1)) {
            ripe = age;
            BlockState state = level.getBlockState(fruit.getFirst());
            ((FruitBlock) state.getBlock()).pick(level, fruit.getFirst(), state);
            picked = age;
            return;
        }
        boolean again = picked >= 0 && fruit.stream().allMatch(p -> level.getBlockState(p).getValue(FruitBlock.STAGE) == 1);
        if (again || age >= LIMIT - 1) {
            check("a sapling grows on its second step", grown >= 0 && grown <= 1);
            check("fruit ripens after its time (tick " + ripe + ")", ripe >= grown + 1199);
            check("picked fruit grows back (" + (again ? age - picked : -1) + " ticks)", again && age - picked >= 1199);
            check("leaves do not decay (" + leaves + " at first)", leaves > 0 && around(level, TIMED, LeavesBlock.class).size() == leaves);
            finish(server);
        }
    }

    private static void finish(MinecraftServer server) {
        started = -1;
        for (String name : new String[] {"saplingChance", "firstRipenDays", "regrowDays"}) {
            config(name, null);
        }
        System.out.println("SELFTEST DONE failures=" + failures);
        server.halt(false);
    }
}
