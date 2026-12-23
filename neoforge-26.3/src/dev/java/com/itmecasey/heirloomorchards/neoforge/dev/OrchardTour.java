package com.itmecasey.heirloomorchards.neoforge.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.config.ConfigEntry;
import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.neoforge.StationBlockEntity;
import com.itmecasey.heirloomorchards.neoforge.Sounds;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.util.RandomSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;

/** Dev only: plants saplings, sprints the game five days, saves screenshots of the grown trees and quits. */
public final class OrchardTour {
    private static final String WORLD = "orchard_tour";
    private static final String[] TREES = {"apple", "orange", "peach", "walnut", "coconut", "mango", "banana", "hazelnut"};
    private static boolean loading;
    private static int step;
    private static int ticks;
    private static int y;

    private OrchardTour() {
    }

    public static void install() {
        String tour = System.getenv("HEIRLOOMORCHARDS_TOUR");
        if ("shapes".equals(tour) || "trees".equals(tour)) {
            ShapeTour.install("trees".equals(tour));
            return;
        }
        if ("holders".equals(tour)) {
            HolderTour.install();
            return;
        }
        BarelyCoreClient.tick(OrchardTour::tick);
    }

    /** Every sound event must resolve to a sound file, whichever of its picks comes up. */
    private static void sounds(Minecraft mc) {
        for (String name : Sounds.NAMES) {
            var event = mc.getSoundManager().getSoundEvent(Identifier.fromNamespaceAndPath(ModInfo.ID, name));
            var random = RandomSource.create(1);
            boolean ok = event != null;
            for (int i = 0; ok && i < 100; i++) {
                var sound = event.getSound(random);
                ok = sound != SoundManager.EMPTY_SOUND && mc.getResourceManager().getResource(sound.getPath()).isPresent();
            }
            System.out.println("ORCHARD-SOUND " + (ok ? "ok " : "MISSING ") + name);
        }
    }

    /** Saplings stand in two rows of four, front row nearer the camera. */
    private static BlockPos at(int i) {
        return new BlockPos(14 - i % 4 * 9, y, 8 + i / 4 * 11);
    }

    private static void tick(Minecraft mc) {
        if (!loading) {
            if (mc.gui.overlay() == null && mc.level == null && mc.gui.screen() != null && ++ticks > 20) {
                sounds(mc);
                start(mc);
            }
            return;
        }
        var server = mc.getSingleplayerServer();
        if (mc.level == null || mc.player == null || mc.gui.screen() != null && step < 8 || server == null) {
            return;
        }
        ticks++;
        switch (step) {
            case 0 -> {
                if (ticks > 40) {
                    y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                    mc.gui.hud.toggle();
                    run("kill @e[type=!player]", "clear @p", "tp @p 0 " + (y + 8) + " -10 0 18");
                    for (int i = 0; i < TREES.length; i++) {
                        run("setblock " + at(i).getX() + " " + y + " " + at(i).getZ() + " heirloomorchards:" + TREES[i] + "_sapling");
                    }
                    // seconds-long ripening instead of days, put back when the tour ends; saplings get their two growth steps at once
                    days(0.02);
                    grow();
                    run("tick sprint 1200t");
                    next();
                }
            }
            // done when the sprint is over and the last tree shows
            case 1 -> {
                if (ticks % 200 == 0) {
                    for (int i = 0; i < TREES.length; i++) {
                        System.out.println("ORCHARD-TOUR " + TREES[i] + " " + mc.level.getBlockState(at(i)) + " sprinting=" + server.tickRateManager().isSprinting());
                    }
                }
                if (ticks > 20 && !server.tickRateManager().isSprinting() && (!mc.level.getBlockState(at(7)).toString().contains("sapling") || ticks > 1000)) {
                    run("time set noon", "weather clear", "kill @e[type=!player]", "tp @p 0 " + (y + 9) + " -9 0 20");
                    next();
                }
            }
            case 2 -> {
                if (ticks > 60 && mc.levelRenderer.hasRenderedAllSections()) {
                    shot(mc, "orchard_wide");
                    next();
                }
            }
            case 3 -> {
                if (ticks > 2) {
                    run("tp @p 14 " + y + " 0.5 0 -18");
                    next();
                }
            }
            case 4 -> {
                if (ticks > 30 && mc.levelRenderer.hasRenderedAllSections()) {
                    shot(mc, "apple_close");
                    next();
                }
            }
            case 5 -> {
                if (ticks > 2) {
                    setUp();
                    next();
                }
            }
            case 6 -> {
                if (ticks > 60 && mc.levelRenderer.hasRenderedAllSections()) {
                    shot(mc, "blocks");
                    next();
                }
            }
            case 7 -> {
                if (ticks > 10) {
                    for (String category : new String[] {"pressing"}) {
                        open(category);
                    }
                    next();
                }
            }
            case 8 -> {
                if (ticks > 40) {
                    System.out.println("ORCHARD-TOUR screen " + (mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getName()));
                    shot(mc, "viewer_" + System.getProperty("orchardViewer", System.getenv("ORCHARD_VIEWER")));
                    next();
                }
            }
            case 9 -> {
                if (ticks > 5) {
                    lookAtRack(mc);
                    next();
                }
            }
            case 10 -> {
                if (ticks > 60) {
                    shot(mc, "looking_at_rack");
                    next();
                }
            }
            case 11 -> {
                if (ticks > 5) {
                    days(null);
                    System.out.println("ORCHARD-TOUR DONE");
                    mc.stop();
                    next();
                }
            }
            default -> {
            }
        }
    }

    /** Shows the HUD and looks at a filled drying rack, so an installed tooltip mod draws its lines. */
    private static void lookAtRack(Minecraft mc) {
        mc.gui.setScreen(null);
        mc.gui.hud.toggle();
        var server = mc.getSingleplayerServer();
        BlockPos rack = new BlockPos(0, y, -8);
        server.execute(() -> {
            var level = server.overworld();
            level.setBlockAndUpdate(rack, BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(ModInfo.ID, "drying_rack"))
                    .defaultBlockState());
            ((StationBlockEntity) level.getBlockEntity(rack)).put(level, null,
                    new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(ModInfo.ID, "plum")), 3));
        });
        run("tp @p 0.5 " + y + " -9.7 0 32");
    }

    private static void setUp() {
        int z = -4;
        run("tp @p 0 " + y + " -11 0 6",
                "fill -8 " + y + " -6 8 " + (y + 5) + " -2 air",
                "setblock -6 " + y + " " + z + " heirloomorchards:fruit_press[stage=1]",
                "setblock -5 " + y + " " + z + " heirloomorchards:drying_rack[stage=2]",
                "setblock -3 " + y + " " + z + " heirloomorchards:pomewood_sign[rotation=8]{front_text:{messages:['Pome','wood','','']}}",
                "setblock -1 " + y + " " + z + " heirloomorchards:citrus_sign[rotation=8]",
                "setblock 1 " + (y + 3) + " " + z + " stone",
                "setblock 1 " + (y + 2) + " " + z + " heirloomorchards:stonefruit_hanging_sign[rotation=8]",
                "setblock 3 " + y + " " + z + " heirloomorchards:maple_log",
                "setblock 3 " + y + " " + (z - 1) + " heirloomorchards:sap_tap[facing=south,stage=2]",
                "summon heirloomorchards:pomewood_boat 5 " + y + " " + z,
                "summon heirloomorchards:palm_chest_boat 7 " + y + " " + z,
                "give @p heirloomorchards:apple_juice", "give @p heirloomorchards:pomewood_sign",
                "give @p heirloomorchards:pruning_shears", "give @p heirloomorchards:empty_apple_cider");
    }

    /** Opens a press page in whichever viewer is installed, through its own call. */
    private static void open(String category) {
        String viewer = System.getenv("ORCHARD_VIEWER");
        try {
            String plugin = "com.itmecasey.heirloomorchards.neoforge.compat.";
            if ("jei".equals(viewer)) {
                Class.forName(plugin + "OrchardJeiPlugin").getMethod("show", String.class).invoke(null, category);
            } else if ("rei".equals(viewer)) {
                Class.forName(plugin + "OrchardReiPlugin").getMethod("show", String.class).invoke(null, category);
            } else if ("bei".equals(viewer)) {
                // BEI draws its recipe popup over an open inventory
                Minecraft mc = Minecraft.getInstance();
                mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
                Class.forName("com.itmecasey.bei.client.ViewerFacade").getMethod("showCategories", java.util.List.class)
                        .invoke(null, java.util.List.of("heirloomorchards:" + category));
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            System.out.println("ORCHARD-TOUR could not open " + viewer + ": " + e + " " + e.getCause());
        }
    }

    private static void days(Double value) {
        for (ConfigEntry entry : BarelyCoreConfigs.entries(ModInfo.ID)) {
            if (entry.name().endsWith("saplingChance") || entry.name().endsWith("firstRipenDays")) {
                entry.set(value == null ? entry.defaultValue() : entry.name().endsWith("saplingChance") ? (Object) 1 : value);
            }
        }
    }

    private static void grow() {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            var level = server.overworld();
            for (int i = 0; i < TREES.length; i++) {
                for (int stage = 0; stage < 2; stage++) {
                    level.getBlockState(at(i)).randomTick(level, at(i), level.getRandom());
                }
            }
        });
    }

    private static void next() {
        step++;
        ticks = 0;
    }

    private static void run(String... lines) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            for (String line : lines) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), line);
            }
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                message -> System.out.println("ORCHARD-TOUR saved " + name));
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
