package com.itmecasey.heirloomorchards.neoforge.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.neoforge.Growth;
import com.itmecasey.heirloomorchards.neoforge.Species;
import com.itmecasey.heirloomorchards.neoforge.Traits;
import com.itmecasey.heirloomorchards.neoforge.TreeBlockEntity;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.Vec3;

/**
 * Dev only: stands every kind of block in rows, draws each one's outline (white) and collision (red) on it, saves pictures and
 * quits. Some pictures have no lines, to look for faces that flicker, and the last aim the crosshair at a block. The tree tour
 * instead grows every kind of tree, plain and ancient, four to a picture.
 */
public final class ShapeTour {
    private static final String WORLD = "shape_tour";
    /** One picture: where to look from, what to place first, whose shapes to draw and whether the player aims at a block. */
    private record Shot(String name, String camera, List<String> blocks, List<BlockPos> drawn, boolean aim) {
    }

    private static final List<Shot> SHOTS = new ArrayList<>();
    private static boolean loading;
    private static int shot = -1;
    private static int ticks;
    private static int y;
    private static int row;
    private static boolean aiming;
    private static boolean trees;

    private ShapeTour() {
    }

    static void install(boolean onlyTrees) {
        trees = onlyTrees;
        BarelyCoreClient.tick(ShapeTour::tick);
    }

    private static void tick(Minecraft mc) {
        if (!loading) {
            if (mc.gui.overlay() == null && mc.level == null && mc.gui.screen() != null && ++ticks > 20) {
                start(mc);
            }
            return;
        }
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null || mc.gui.screen() != null) {
            return;
        }
        ticks++;
        if (shot < 0) {
            if (ticks > 40) {
                y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                mc.gui.hud.toggle();
                run("kill @e[type=!player]", "clear @p", "time set noon", "weather clear", "gamemode spectator @p");
                if (trees) {
                    planTrees();
                } else {
                    plan();
                }
                shot = 0;
                place();
            }
            return;
        }
        Shot now = SHOTS.get(shot);
        draw(mc, now);
        if (ticks > (trees ? 100 : 40) && mc.levelRenderer.hasRenderedAllSections()) {
            if (now.aim() && ticks < 60) {
                System.out.println("ORCHARD-SHAPES " + now.name() + " aims at " + (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                        ? mc.level.getBlockState(hit.getBlockPos()).toString() : "nothing"));
            }
            Screenshot.grab(mc.gameDirectory, (trees ? "tree_" : "shape_") + now.name() + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                    message -> System.out.println("ORCHARD-SHAPES saved " + now.name()));
            if (++shot == SHOTS.size()) {
                System.out.println("ORCHARD-SHAPES DONE");
                mc.stop();
                loading = false;
                ticks = Integer.MIN_VALUE;
                return;
            }
            place();
        }
    }

    private static void place() {
        Shot next = SHOTS.get(shot);
        List<String> lines = new ArrayList<>(next.blocks());
        if (next.aim()) {
            // the crosshair and the outline are part of the HUD, shown from the first aimed picture on
            if (!aiming) {
                Minecraft.getInstance().gui.hud.toggle();
                aiming = true;
            }
            lines.add("gamemode creative @p");
        }
        lines.add("tp @p " + next.camera());
        run(lines.toArray(String[]::new));
        ticks = 0;
    }

    private static void draw(Minecraft mc, Shot now) {
        for (BlockPos pos : now.drawn()) {
            BlockState state = mc.level.getBlockState(pos);
            state.getCollisionShape(mc.level, pos).forAllEdges((x0, y0, z0, x1, y1, z1) -> line(pos, x0, y0, z0, x1, y1, z1, 0xFFFF2020, 4));
            state.getShape(mc.level, pos).forAllEdges((x0, y0, z0, x1, y1, z1) -> line(pos, x0, y0, z0, x1, y1, z1, 0xFFFFFFFF, 2));
        }
    }

    private static void line(BlockPos pos, double x0, double y0, double z0, double x1, double y1, double z1, int color, float width) {
        Gizmos.line(new Vec3(pos.getX() + x0, pos.getY() + y0, pos.getZ() + z0), new Vec3(pos.getX() + x1, pos.getY() + y1, pos.getZ() + z1),
                color, width);
    }

    /** A new row of blocks far from the others, seen from the north and a little above. */
    private static final class Row {
        final int z = row++ * 24;
        final List<String> blocks = new ArrayList<>();
        final List<BlockPos> drawn = new ArrayList<>();

        void set(int x, int up, String state) {
            blocks.add("setblock " + x + " " + (y + up) + " " + z + " " + state);
            drawn.add(new BlockPos(x, y + up, z));
        }

        void shot(String name, double x, double up, double back, float yaw, float pitch) {
            // the spectator's eyes are 1.62 above the given height
            SHOTS.add(new Shot(name, x + " " + (y + up - 1.62) + " " + (z + .5 - back) + " " + yaw + " " + pitch, blocks,
                    drawn, false));
        }

        void plain(String name, double x, double up, double back, float yaw, float pitch) {
            SHOTS.add(new Shot(name, x + " " + (y + up - 1.62) + " " + (z + .5 - back) + " " + yaw + " " + pitch, blocks,
                    List.of(), false));
        }
    }

    private static void plan() {
        String mod = ModInfo.ID + ":";
        Row press = new Row();
        Row rack = new Row();
        for (int i = 0; i < 3; i++) {
            press.set(4 - i * 2, 0, mod + "fruit_press[stage=" + i + "]");
            rack.set(4 - i * 2, 0, mod + "drying_rack[stage=" + i + "]");
        }
        press.shot("press", 3.6, 2.3, 3.6, 22, 22);
        rack.shot("rack", 3.6, 2.3, 3.6, 22, 22);
        rack.plain("rack_close_empty", 5.6, 1.7, 1.4, 35, 30);
        rack.plain("rack_close_fresh", 3.6, 1.7, 1.4, 35, 30);
        rack.plain("rack_close_dried", 1.6, 1.7, 1.4, 35, 30);
        rack.plain("rack_top", 2.5, 3.4, .6, 0, 74);
        rack.plain("rack_side", 6.6, 1, 1.6, 45, 5);
        press.plain("press_close", 3.6, 1.8, 1.4, 35, 30);

        Row taps = new Row();
        String[] facings = {"south", "west", "north", "east"};
        int[][] behind = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
        for (int i = 0; i < 4; i++) {
            int x = 9 - i * 3;
            taps.blocks.add("setblock " + (x + behind[i][0]) + " " + y + " " + (taps.z + behind[i][1]) + " " + mod + "maple_log");
            taps.set(x, 0, mod + "sap_tap[facing=" + facings[i] + ",stage=" + Math.min(2, i) + "]");
        }
        taps.shot("taps", 5, 2.6, 4.6, 0, 26);
        taps.shot("taps_side", 11.5, 2.4, 2.5, 55, 22);

        List<String> fruit = new ArrayList<>();
        List<String> saplings = new ArrayList<>();
        for (Species species : Species.values()) {
            saplings.add(species.id());
        }
        BuiltInRegistries.BLOCK.keySet().stream().filter(id -> id.getNamespace().equals(ModInfo.ID) && id.getPath().startsWith("hanging_"))
                .filter(id -> !id.getPath().endsWith("_sign")).map(id -> id.getPath()).sorted().forEach(fruit::add);
        for (int from = 0; from < fruit.size(); from += 7) {
            Row hanging = new Row();
            for (int i = 0; i < 7 && from + i < fruit.size(); i++) {
                int x = 6 - i * 2;
                hanging.blocks.add("setblock " + x + " " + (y + 2) + " " + hanging.z + " " + mod + "apple_leaves[persistent=true]");
                hanging.set(x, 1, mod + fruit.get(from + i) + "[stage=3]");
            }
            hanging.shot("fruit_" + from / 7, .5, 1.6, 6, 0, 0);
        }
        for (String kind : new String[] {"apple_red", "banana", "cherry", "coffee", "persimmon"}) {
            String block = kind.equals("cherry") ? "hanging_sweet_cherry" : "hanging_" + kind;
            Row stages = new Row();
            for (int i = 0; i < 4; i++) {
                int x = 3 - i * 2;
                stages.blocks.add("setblock " + x + " " + (y + 2) + " " + stages.z + " " + mod + "apple_leaves[persistent=true]");
                stages.set(x, 1, mod + block + "[stage=" + i + "]");
            }
            stages.shot("stages_" + kind, .5, 1.6, 3.6, 0, 0);
        }
        Row aimed = null;
        for (int from = 0; from < saplings.size(); from += 8) {
            Row row8 = new Row();
            aimed = aimed == null ? row8 : aimed;
            for (int i = 0; i < 8; i++) {
                row8.set(7 - i * 2, 0, mod + saplings.get(from + i) + "_sapling");
            }
            row8.shot("saplings_" + from / 8, .5, 2.6, 7, 0, 18);
        }

        Row banana = new Row();
        for (int i = 0; i < 4; i++) {
            int x = 9 - i * 6;
            banana.set(x, 0, mod + "banana_stem");
            banana.set(x, 1, mod + "banana_stem");
            banana.set(x, 2, mod + "banana_stem");
            banana.set(x, 3, mod + "banana_plant[stage=" + i + "]");
        }
        banana.shot("banana", .5, 4, 12, 0, 6);
        banana.shot("banana_crown", -6.5, 4.6, 3.6, 20, 14);

        Row wood = new Row();
        String[] parts = {"stairs", "slab", "fence", "fence_gate", "button[face=floor]", "pressure_plate", "door", "trapdoor", "sign",
                "leaves", "log", "planks"};
        for (int i = 0; i < parts.length; i++) {
            String name = parts[i].equals("leaves") ? "apple_leaves[persistent=true]" : "pomewood_" + parts[i];
            wood.set(11 - i * 2, 0, mod + name);
        }
        wood.shot("wood", .5, 4, 11, 0, 17);

        // the game's own selection outline, with the crosshair on the block
        aim("aim_press", press, 4, .5);
        aim("aim_rack", rack, 2, .9);
        aim("aim_sapling", aimed, 1, .4);
    }

    /** Every kind of tree with its ripe fruit, first as it grows from a sapling and then as an ancient one. */
    private static void planTrees() {
        var server = Minecraft.getInstance().getSingleplayerServer();
        Species[] all = Species.values();
        for (boolean ancient : new boolean[] {false, true}) {
            int apart = ancient ? 14 : 10;
            for (int from = 0; from < all.length; from += 4) {
                int z = row++ * 48;
                StringBuilder name = new StringBuilder(ancient ? "ancient" : "plain");
                for (int i = 0; i < 4 && from + i < all.length; i++) {
                    Species species = all[from + i];
                    name.append('_').append(species.id());
                    BlockPos at = new BlockPos((int) ((1.5 - i) * apart), y, z);
                    int size = ancient && species != Species.BANANA ? TreeBlockEntity.GIANT : TreeBlockEntity.STANDARD;
                    server.execute(() -> {
                        var level = server.overworld();
                        boolean grew = Growth.grow(species, level, at, level.getRandom(),
                                new Growth.Start(Traits.WILD, size, level.getGameTime(), true, ancient));
                        System.out.println("ORCHARD-SHAPES " + (ancient ? "ancient " : "") + species.id() + " grew " + grew);
                    });
                }
                double back = apart * 1.9;
                SHOTS.add(new Shot(name.toString(), "0 " + (y + 6 - 1.62) + " " + (z - back) + " 0 6", List.of(), List.of(), false));
            }
        }
    }

    /** Stands the player just north of a placed block and looks down at it. */
    private static void aim(String name, Row on, int x, double up) {
        double pitch = Math.toDegrees(Math.atan2(1.62 - up, 1.8));
        SHOTS.add(new Shot(name, (x + .5) + " " + y + " " + (on.z - 1.3) + " 0 " + pitch, on.blocks, List.of(), true));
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
