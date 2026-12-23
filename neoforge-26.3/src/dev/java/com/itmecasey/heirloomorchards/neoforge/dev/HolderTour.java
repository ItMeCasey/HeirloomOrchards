package com.itmecasey.heirloomorchards.neoforge.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.config.ConfigEntry;
import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.neoforge.SapTapBlock;
import com.itmecasey.heirloomorchards.neoforge.StationBlockEntity;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;

/** Dev only: presses, racks and taps at every fill, photographed, then changed by hand and hopper and read back from disk. */
public final class HolderTour {
    private static final String WORLD = "holder_tour";
    private static final int Y = -60;
    private static final List<Step> STEPS = new ArrayList<>();
    private static int step;
    private static int ticks;
    private static boolean loading;

    private record Step(int delay, Runnable action) {
    }

    private HolderTour() {
    }

    static void install() {
        plan();
        BarelyCoreClient.tick(HolderTour::tick);
    }

    private static void plan() {
        then(40, () -> {
            Minecraft.getInstance().gui.hud.toggle();
            run("gamemode spectator @p", "time set noon", "weather clear", "gamerule advance_time false", "kill @e[type=!player]",
                    "fill -20 " + Y + " -10 40 " + (Y + 4) + " 40 air");
        });
        then(10, () -> server(HolderTour::build));
        // the finished batches of the short presses and the dried rack
        then(120, () -> server(HolderTour::fresh));
        String[] presses = {"empty", "part", "full", "pressing", "done", "waiting"};
        for (int i = 0; i < presses.length; i++) {
            view("press_" + presses[i], i * 2, 0, 1.3);
        }
        view("rack_empty_part", 1, 6, 2.0);
        view("rack_full_dried", 5, 6, 2.0);
        view("tap_maple", 2, 12, 2.6);
        view("tap_rubber_bucket", 9, 12, 2.6);
        view("tap_east", 14, 12, 2.0);
        then(5, () -> look(2, 12, 0.7, 65));
        shot("tap_half_above");
        // by hand and by hopper while watched: the client must follow
        then(5, () -> server(level -> {
            station(level, 6, 6).take(level, null);
            station(level, 6, 6).take(level, null);
            put(level, 0, 0, "apple", 3, "minecraft:");
            station(level, 6, 0).take(level, null);
            BlockPos hopper = new BlockPos(2, Y + 1, 6);
            level.setBlockAndUpdate(hopper, BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:hopper")).defaultBlockState());
            ((Container) level.getBlockEntity(hopper)).setItem(0, stack("plum", 3));
        }));
        // what was taken out by nobody lies about as items, which would hide what is still in
        then(20, () -> {
            run("kill @e[type=item]");
            server(level -> System.out.println("ORCHARD-TOUR left in the taken rack " + station(level, 6, 6).contents()
                    + ", in the hopper's " + station(level, 2, 6).contents()));
        });
        view("changed_press_started", 0, 0, 1.3);
        view("changed_press_taken", 6, 0, 1.3);
        view("changed_rack_taken", 6, 6, 1.3);
        view("changed_rack_hopper", 2, 6, 1.3);
        // away until the chunks unload, then back: everything is sent afresh
        then(5, () -> run("tp @p 3000 " + (Y + 20) + " 3000"));
        then(200, () -> look(5, 6, 2.0, 35));
        shot("reload_rack");
        view("reload_press", 4, 0, 1.3);
        view("reload_tap", 9, 12, 2.6);
        then(5, () -> {
            System.out.println("ORCHARD-TOUR DONE");
            Minecraft.getInstance().stop();
        });
    }

    /** Presses at z 0, racks at z 6, taps at z 12, two blocks apart. */
    private static void build(ServerLevel level) {
        for (int x = 0; x <= 10; x += 2) {
            set("fruit_press", x, 0);
        }
        for (int x = 0; x <= 6; x += 2) {
            set("drying_rack", x, 6);
        }
        time("pressSeconds", 1.0);
        time("dryMinutes", 0.02);
        level.getServer().execute(() -> {
            // done: three bottles of cider pressed and left standing
            put(level, 8, 0, "apple", 4, "minecraft:");
            put(level, 8, 0, "empty_apple_cider", 1, "");
            container(level, 6, 0).setItem(2, stack("cherry_juice", 3));
            put(level, 6, 6, "plum", 1, "");
            put(level, 6, 6, "pear", 1, "");
            put(level, 6, 6, "minecraft:apple", 1, "");
            put(level, 6, 6, "banana_bunch", 1, "");
            put(level, 6, 6, "apricot", 1, "");
            put(level, 6, 6, "peach", 1, "");
        });
    }

    private static void fresh(ServerLevel level) {
        time("pressSeconds", 120.0);
        time("dryMinutes", 30.0);
        put(level, 2, 0, "minecraft:apple", 2, "");
        put(level, 4, 0, "minecraft:apple", 4, "");
        put(level, 6, 0, "orange", 2, "");
        put(level, 6, 0, "minecraft:glass_bottle", 1, "");
        container(level, 10, 0).setItem(0, stack("pear", 4));
        container(level, 10, 0).setItem(1, stack("empty_apple_cider", 3));
        put(level, 2, 6, "plum", 1, "");
        put(level, 2, 6, "fig", 1, "");
        for (String fruit : new String[] {"plum", "peach", "pear", "mango", "fig", "persimmon"}) {
            put(level, 4, 6, fruit, 1, "");
        }
        // taps: empty, half, full; full again on rubber; a filled bucket, waiting buckets and one turned east
        tap(level, 0, "maple_log", 0, "north");
        tap(level, 2, "maple_log", 1, "north");
        tap(level, 4, "maple_log", 2, "north");
        tap(level, 6, "rubberwood_log", 1, "north");
        tap(level, 8, "rubberwood_log", 2, "north");
        tap(level, 10, "maple_log", 2, "north");
        container(level, 10, 12).setItem(0, stack("minecraft:bucket", 1));
        tap(level, 12, "maple_log", 1, "north");
        container(level, 12, 12).setItem(0, stack("minecraft:bucket", 2));
        tap(level, 14, "maple_log", 2, "east");
    }

    private static void tap(ServerLevel level, int x, String log, int stage, String facing) {
        int lx = facing.equals("east") ? x + 1 : x;
        int lz = facing.equals("east") ? 12 : 11;
        level.setBlockAndUpdate(new BlockPos(lx, Y, lz), block(log).defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(x, Y, 12), block("sap_tap").defaultBlockState()
                .setValue(SapTapBlock.FACING, Direction.byName(facing)).setValue(SapTapBlock.STAGE, stage));
    }

    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(ModInfo.ID, name));
    }

    private static void set(String block, int x, int z) {
        run("setblock " + x + " " + Y + " " + z + " heirloomorchards:" + block);
    }

    private static ItemStack stack(String name, int count) {
        Identifier id = name.contains(":") ? Identifier.parse(name) : Identifier.fromNamespaceAndPath(ModInfo.ID, name);
        return new ItemStack(BuiltInRegistries.ITEM.getValue(id), count);
    }

    private static StationBlockEntity station(ServerLevel level, int x, int z) {
        return (StationBlockEntity) level.getBlockEntity(new BlockPos(x, Y, z));
    }

    private static Container container(ServerLevel level, int x, int z) {
        return (Container) level.getBlockEntity(new BlockPos(x, Y, z));
    }

    private static void put(ServerLevel level, int x, int z, String item, int count, String namespace) {
        boolean ok = station(level, x, z).put(level, null, stack(namespace + item, count));
        System.out.println("ORCHARD-TOUR put " + item + " x" + count + " at " + x + "," + z + " " + ok);
    }

    private static void time(String name, double value) {
        for (ConfigEntry entry : BarelyCoreConfigs.entries(ModInfo.ID)) {
            if (entry.name().endsWith(name)) {
                entry.set(value);
            }
        }
    }

    private static void view(String name, double x, int z, double back) {
        then(5, () -> look(x, z, back, 32));
        shot(name);
    }

    private static void look(double x, int z, double back, int pitch) {
        double eye = Y + 0.6 + back * Math.tan(Math.toRadians(pitch));
        run("tp @p " + (x + 0.5) + " " + (eye - 1.62) + " " + (z + 0.5 + back) + " 180 " + pitch);
    }

    private static void shot(String name) {
        then(40, () -> Screenshot.grab(Minecraft.getInstance().gameDirectory, "holder_" + name + ".png",
                Minecraft.getInstance().gameRenderer.mainRenderTarget(), 1, message -> System.out.println("ORCHARD-TOUR saved " + name)));
    }

    private static void then(int wait, Runnable action) {
        STEPS.add(new Step(wait, action));
    }

    private static void tick(Minecraft mc) {
        if (!loading) {
            if (mc.gui.overlay() == null && mc.level == null && mc.gui.screen() != null && ++ticks > 20) {
                start(mc);
            }
            return;
        }
        if (mc.level == null || mc.player == null || mc.gui.screen() != null || mc.getSingleplayerServer() == null || step >= STEPS.size()) {
            return;
        }
        if (++ticks > STEPS.get(step).delay()) {
            ticks = 0;
            STEPS.get(step++).action().run();
        }
    }

    private static void server(java.util.function.Consumer<ServerLevel> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.overworld()));
    }

    private static void run(String... lines) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            for (String line : lines) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), line);
            }
        });
    }

    private static void start(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        LevelStorageSource source = mc.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        loading = true;
        ticks = 0;
        mc.createWorldOpenFlows().createFreshLevel(WORLD, new LevelSettings(WORLD, GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
                new WorldOptions(0L, false, false), registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
                        .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
    }
}
