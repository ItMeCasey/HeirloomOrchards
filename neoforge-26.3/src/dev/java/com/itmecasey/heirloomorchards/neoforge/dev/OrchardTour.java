package com.itmecasey.heirloomorchards.neoforge.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.config.ConfigEntry;
import com.itmecasey.heirloomorchards.ModInfo;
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
        BarelyCoreClient.tick(OrchardTour::tick);
    }

    /** Saplings stand in two rows of four, front row nearer the camera. */
    private static BlockPos at(int i) {
        return new BlockPos(14 - i % 4 * 9, y, 8 + i / 4 * 11);
    }

    private static void tick(Minecraft mc) {
        if (!loading) {
            if (mc.gui.overlay() == null && mc.level == null && mc.gui.screen() != null && ++ticks > 20) {
                start(mc);
            }
            return;
        }
        var server = mc.getSingleplayerServer();
        if (mc.level == null || mc.player == null || mc.gui.screen() != null || server == null) {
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
