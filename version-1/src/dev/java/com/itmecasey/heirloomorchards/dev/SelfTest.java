package com.itmecasey.heirloomorchards.dev;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.config.ConfigEntry;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.heirloomorchards.ItemData;
import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.StationBlockEntity;
import com.itmecasey.heirloomorchards.Content;
import com.itmecasey.heirloomorchards.FruitBlock;
import com.itmecasey.heirloomorchards.Growth;
import com.itmecasey.heirloomorchards.Settings;
import com.itmecasey.heirloomorchards.Sounds;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import com.itmecasey.heirloomorchards.Species;
import com.itmecasey.heirloomorchards.SapTapBlock;
import com.itmecasey.heirloomorchards.Graft;
import com.itmecasey.heirloomorchards.Traits;
import com.itmecasey.heirloomorchards.TreeBlockEntity;
import com.itmecasey.heirloomorchards.WildTreeFeature;
import com.itmecasey.heirloomorchards.OrchardContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Items;
import net.minecraft.world.Container;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Headless self test: runs on a real server, prints SELFTEST lines and stops the server. Growth over time is checked with the
 * game sprinting ({@code /tick sprint}) and short configured times, and it ends on what happens in the world, not on a timer.
 */
public final class SelfTest {
    static final int Y = 200;
    /** Game ticks after which the timed check gives up. */
    private static final int LIMIT = 20000;
    private static int failures;
    private static long started = -1;
    private static long grown = -1;
    private static long ripe = -1;
    private static long picked = -1;
    private static int leaves;
    private static int sizes;
    private static final BlockPos TIMED = new BlockPos(0, Y, -48);

    private static int waited;

    private SelfTest() {
    }

    public static void install() {
        BarelyCoreEvents.serverTick(server -> {
            // a new world writes its config file, and the loader's reload of it would undo settings the checks change
            if (waited < 100) {
                if (++waited == 100) {
                    guard(server, () -> start(server));
                }
            } else if (started >= 0) {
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

    static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println("SELFTEST " + (ok ? "PASS " : "FAIL ") + name);
    }

    private static void command(MinecraftServer server, String line) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), line);
    }

    static Block block(String path) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, path));
    }

    private static final java.util.Map<String, Object> FILE = new java.util.HashMap<>();

    static void config(String name, Object value) {
        // in memory where a setting has its own field: writing the file over and over races the loader's reload of it
        try {
            java.lang.reflect.Field field = com.itmecasey.heirloomorchards.Settings.class.getField(name);
            if (field.getType() == java.util.function.Supplier.class) {
                FILE.putIfAbsent(name, field.get(null));
                field.set(null, value == null ? FILE.get(name) : (java.util.function.Supplier<Object>) () -> value);
                return;
            }
        } catch (NoSuchFieldException e) {
            // set through the config below
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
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

    static List<BlockPos> around(ServerLevel level, BlockPos base, Class<? extends Block> type) {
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
        sounds();
        ShapeChecks.run();
        command(server, "forceload add -16 -64 160 160");
        // the test world is kept between runs, so last run's trees go first
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-16, Y - 1, -64), new BlockPos(160, Y + 20, 160))) {
            if (!level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
            }
        }
        for (Species species : Species.values()) {
            tree(level, species, new BlockPos(species.ordinal() % 8 * 16, Y, species.ordinal() / 8 * 16 - 16));
        }
        traits(level);
        varieties(level);
        grafting(level);
        shownContents(level);
        bananaFalls(level);
        bananaItem(level);
        Later.start(server, level);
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

    /** Every sound event is registered, has a subtitle in the language file, and every clip it names is in the mod. */
    private static void sounds() {
        String root = "/assets/" + ModInfo.ID + "/";
        try (var sounds = SelfTest.class.getResourceAsStream(root + "sounds.json");
                var lang = SelfTest.class.getResourceAsStream(root + "lang/en_us.json")) {
            var events = JsonParser.parseString(new String(sounds.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            var names = JsonParser.parseString(new String(lang.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            for (String name : Sounds.NAMES) {
                check("sound event " + name + " is registered, defined and subtitled",
                        BuiltInRegistries.SOUND_EVENT.containsKey(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, name))
                                && events.has(name) && names.has("subtitles." + ModInfo.ID + "." + name)
                                && !events.getAsJsonObject(name).getAsJsonArray("sounds").isEmpty()
                                && events.getAsJsonObject(name).getAsJsonArray("sounds").asList().stream().allMatch(clip -> SelfTest.class.getResource(root
                                        + "sounds/" + ResourceLocation.parse(clip.getAsJsonObject().get("name").getAsString()).getPath() + ".ogg") != null));
            }
            check("sounds.json has no event that is not registered", events.size() == Sounds.NAMES.size());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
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
            ok &= fruit.size() == 1 && fruit.getFirst().equals(pos.above(Settings.bananaStemHeight.get()))
                    && level.getBlockState(pos).is(block("banana_stem")) && level.getBlockState(pos.above()).is(block("banana_stem"));
        } else {
            ok &= leafs.size() >= 8 && level.getBlockState(pos).is(block(speciesLog(species)))
                    && leafs.stream().allMatch(p -> level.getBlockState(p).getValue(LeavesBlock.DISTANCE) < 7);
            ok &= !species.bearsFruit() ? fruit.isEmpty() : suited ? fruit.size() >= 6 && fruit.size() <= 10
                    : fruit.size() >= 3 && fruit.size() <= 5;
        }
        check(species.id() + " grows: " + about, ok);
        for (BlockPos at : fruit) {
            BlockState state = level.getBlockState(at);
            List<net.minecraft.world.item.ItemStack> none = Block.getDrops(state, level, at, null, null, net.minecraft.world.item.ItemStack.EMPTY);
            List<net.minecraft.world.item.ItemStack> one = Block.getDrops(state.setValue(FruitBlock.STAGE, FruitBlock.RIPE), level, at, null, null, net.minecraft.world.item.ItemStack.EMPTY);
            String wanted = ((FruitBlock) state.getBlock()).fruit.item();
            // a broken banana plant also gives its sapling back, ripe or not
            int extra = species == Species.BANANA ? 1 : 0;
            check(species.id() + " fruit drops " + wanted + " only when ripe", none.size() == extra && one.size() == 1 + extra
                    && one.stream().anyMatch(s -> s.is(Content.item(wanted))) && none.stream().noneMatch(s -> s.is(Content.item(wanted))));
            break;
        }
    }

    private static void bananaFalls(ServerLevel level) {
        BlockPos pos = new BlockPos(120, Y, 80);
        level.setBlockAndUpdate(pos.below(), Blocks.DIRT.defaultBlockState());
        Growth.grow(Species.BANANA, level, pos, level.getRandom(), Traits.WILD);
        BlockPos crown = pos.above(Settings.bananaStemHeight.get());
        level.destroyBlock(pos.above(), true);
        check("breaking a banana stem takes the whole plant down", level.getBlockState(pos).isAir() && level.getBlockState(crown).isAir());
    }

    /** Only the sapling makes a banana plant. */
    private static void bananaItem(ServerLevel level) {
        check("the banana crown and stem have no item", !BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "banana_plant"))
                && !BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "banana_stem")));
        BlockPos pos = new BlockPos(130, Y, 80);
        level.setBlockAndUpdate(pos.below(), Blocks.DIRT.defaultBlockState());
        Growth.grow(Species.BANANA, level, pos, level.getRandom(), Traits.WILD);
        BlockPos crown = pos.above(Settings.bananaStemHeight.get());
        check("picking any part of a banana plant gives its sapling",
                level.getBlockState(pos).getBlock().getCloneItemStack(level, pos, level.getBlockState(pos)).is(Content.item("banana_sapling"))
                        && level.getBlockState(crown).getBlock().getCloneItemStack(level, crown, level.getBlockState(crown)).is(Content.item("banana_sapling")));
    }

    private static void traits(ServerLevel level) {
        Traits best = new Traits(5, 5, 5, 5, -1);
        config("fruitMin", 6);
        config("fruitMax", 6);
        BlockPos pos = new BlockPos(0, Y, 80);
        level.setBlockAndUpdate(pos.below(), Blocks.DIRT.defaultBlockState());
        boolean suited = Settings.likesClimate(Species.APPLE, level, pos);
        Growth.grow(Species.APPLE, level, pos, level.getRandom(), best);
        List<BlockPos> fruit = around(level, pos, FruitBlock.class);
        check("five yield stars add two fruit (" + fruit.size() + ")", !suited || fruit.size() == 8);
        BlockPos partner = pos.offset(8, 0, 0);
        level.setBlockAndUpdate(partner.below(), Blocks.DIRT.defaultBlockState());
        Growth.grow(Species.PEAR, level, partner, level.getRandom(), new Traits(3, 3, 3, 3, -1));
        BlockPos at = fruit.getFirst();
        TreeBlockEntity entity = (TreeBlockEntity) level.getBlockEntity(at);
        check("fruit remembers its tree's traits", entity.traits().equals(best) && entity.tree() == pos.asLong());
        check("traits survive saving", ((TreeBlockEntity) BlockEntity.loadStatic(at, level.getBlockState(at),
                entity.saveWithFullMetadata(level.registryAccess()), level.registryAccess())).traits().equals(best));
        config("seedChance", 1.0);
        // the two crowns can be more than the default range apart, depending on where their fruit grew
        config("pollinationRange", 16);
        FruitBlock block = (FruitBlock) level.getBlockState(at).getBlock();
        boolean stars = true;
        boolean crossed = false;
        for (int i = 0; i < 100; i++) {
            List<ItemStack> picked = block.harvest(level, at);
            stars &= picked.size() == 2 && ItemData.flavor(picked.getFirst()) == 5;
            Traits seed = ItemData.traits(picked.get(1));
            crossed |= seed.speed() < 5;
        }
        check("picking gives flavor stars and a seeded sapling", stars);
        check("a partner tree of the family crosses the seed", crossed);
        config("pollinationRange", 8);
        config("seedChance", null);
        config("fruitMin", null);
        config("fruitMax", null);
        ItemStack sapling = best.sapling(new ItemStack(Content.item("apple_sapling")));
        BlockPos planted = pos.offset(-8, 0, 0);
        level.setBlockAndUpdate(planted.below(), Blocks.DIRT.defaultBlockState());
        BlockState state = block("apple_sapling").defaultBlockState();
        level.setBlockAndUpdate(planted, state);
        state.getBlock().setPlacedBy(level, planted, state, null, sapling);
        List<ItemStack> back = Block.getDrops(state, level, planted, level.getBlockEntity(planted), null, net.minecraft.world.item.ItemStack.EMPTY);
        check("a planted sapling keeps its stars", back.size() == 1 && best.equals(ItemData.traits(back.getFirst())));
    }

    private static void varieties(ServerLevel level) {
        Traits crab = new Traits(1, 1, 1, 1, 4);
        ItemStack sapling = crab.sapling(new ItemStack(Content.item("apple_sapling")));
        check("a one star sapling keeps its fruit variety", crab.equals(ItemData.traits(sapling)));
        check("a wild sapling stays plain", Traits.WILD.equals(ItemData.traits(Traits.WILD.sapling(new ItemStack(Content.item("apple_sapling"))))));
        BlockState state = block("apple_sapling").defaultBlockState();
        for (String palm : new String[] {"coconut", "date", "apple"}) {
            BlockPos pos = new BlockPos(80, Y, 80);
            level.setBlockAndUpdate(pos.below(), Blocks.SAND.defaultBlockState());
            boolean stands = block(palm + "_sapling").defaultBlockState().canSurvive(level, pos);
            check(palm + " sapling " + (palm.equals("apple") ? "does not stand" : "stands") + " on sand", stands != palm.equals("apple"));
        }
        redSand(level);
    }

    /** What can grow wild on red or plain sand can be planted there again, and nothing else grows wild on it. */
    private static void redSand(ServerLevel level) {
        BlockPos pos = new BlockPos(80, Y, 140);
        level.setBlockAndUpdate(pos.below(), Blocks.RED_SAND.defaultBlockState());
        for (String tree : new String[] {"orange", "lemon", "fig", "pomegranate", "olive", "almond", "pistachio", "carob", "date"}) {
            check(tree + " sapling stands on red sand", block(tree + "_sapling").defaultBlockState().canSurvive(level, pos));
        }
        check("an apple sapling does not stand on red sand", !block("apple_sapling").defaultBlockState().canSurvive(level, pos));
        config("climateMatters", false);
        boolean apple = new WildTreeFeature(List.of("apple"), false).plant(level, level.getRandom(), pos);
        boolean fig = new WildTreeFeature(List.of("apple", "fig"), false).plant(level, level.getRandom(), pos);
        check("only a tree that can be replanted grows wild on red sand", !apple && fig
                && level.getBlockState(pos).is(block("orchardwood_log")));
        BlockPos sand = pos.offset(20, 0, 0);
        level.setBlockAndUpdate(sand.below(), Blocks.SAND.defaultBlockState());
        check("an orange does not grow wild on plain sand", !new WildTreeFeature(List.of("orange"), false)
                .plant(level, level.getRandom(), sand));
        config("climateMatters", null);
    }

    private static void grafting(ServerLevel level) {
        BlockPos pos = new BlockPos(48, Y, 80);
        level.setBlockAndUpdate(pos.below(), Blocks.DIRT.defaultBlockState());
        config("fruitMin", 6);
        config("fruitMax", 6);
        Growth.grow(Species.PLUM, level, pos, level.getRandom(), Traits.WILD);
        config("fruitMin", null);
        config("fruitMax", null);
        List<BlockPos> fruit = around(level, pos, FruitBlock.class);
        Traits fine = new Traits(4, 4, 4, 4, -1);
        check("a cutting will not take on an unrelated tree", !graft(level, fruit.get(0), "orange", fine));
        boolean three = graft(level, fruit.get(0), "peach", fine) && graft(level, fruit.get(1), "apricot", fine);
        check("related cuttings graft, three kinds on one tree", three);
        check("a fourth kind does not", !graft(level, fruit.get(2), "sweet_cherry", fine));
        BlockState grafted = level.getBlockState(fruit.get(0));
        ItemStack cutting = ((FruitBlock) grafted.getBlock()).cutting(level, fruit.get(0));
        check("a cutting carries the grafted fruit and its stars", ItemData.graft(cutting).fruit().equals("peach")
                && fine.equals(ItemData.traits(cutting)) && level.getBlockTicks().hasScheduledTick(fruit.get(0), grafted.getBlock()));

        BlockPos log = new BlockPos(64, Y, 80);
        level.setBlockAndUpdate(log, block("maple_log").defaultBlockState());
        BlockPos tap = log.south();
        level.setBlockAndUpdate(tap, block("sap_tap").defaultBlockState());
        for (int i = 0; i < 2; i++) {
            level.getBlockState(tap).tick(level, tap, level.getRandom());
        }
        check("a tap on a maple fills in two steps", level.getBlockState(tap).getValue(SapTapBlock.STAGE) == 2);
        check("every log strips", BuiltInRegistries.BLOCK.keySet().stream()
                .filter(k -> k.getNamespace().equals(ModInfo.ID) && k.getPath().endsWith("_log") && !k.getPath().startsWith("stripped_"))
                .allMatch(k -> BuiltInRegistries.BLOCK.containsKey(ResourceLocation.fromNamespaceAndPath(ModInfo.ID,
                        "stripped_" + k.getPath().replace("ancient_", "")))));
    }

    /** What a client is sent to draw a rack and a tap by. */
    private static void shownContents(ServerLevel level) {
        BlockPos rack = new BlockPos(70, Y, 80);
        level.setBlockAndUpdate(rack, block("drying_rack").defaultBlockState());
        StationBlockEntity station = (StationBlockEntity) level.getBlockEntity(rack);
        station.put(level, null, new ItemStack(Content.item("plum")));
        StationBlockEntity seen = new StationBlockEntity(rack, level.getBlockState(rack));
        seen.loadWithComponents(station.getUpdateTag(level.registryAccess()), level.registryAccess());
        check("a rack sends what is on it", station.getUpdatePacket() != null && seen.getItem(0).is(Content.item("plum")));
        BlockPos tap = new BlockPos(72, Y, 80);
        level.setBlockAndUpdate(tap, block("sap_tap").defaultBlockState());
        Container pail = (Container) level.getBlockEntity(tap);
        pail.setItem(0, new ItemStack(Items.BUCKET, 2));
        BlockEntity sent = (BlockEntity) pail;
        check("a tap sends the buckets hung on it",
                sent.getUpdatePacket() != null && !sent.getUpdateTag(level.registryAccess()).isEmpty());
        level.removeBlock(rack, false);
        level.removeBlock(tap, false);
    }

    private static boolean graft(ServerLevel level, BlockPos at, String fruit, Traits traits) {
        return ((FruitBlock) level.getBlockState(at).getBlock()).graft(level, at, new Graft(fruit), traits);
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
        if (grown >= 0 && ripe < 0 && !fruit.isEmpty()) {
            fruit.forEach(p -> sizes |= 1 << level.getBlockState(p).getValue(FruitBlock.STAGE));
        }
        if (grown >= 0 && ripe < 0 && !fruit.isEmpty() && fruit.stream().allMatch(p -> level.getBlockState(p).getValue(FruitBlock.STAGE) == FruitBlock.RIPE)) {
            ripe = age;
            BlockState state = level.getBlockState(fruit.getFirst());
            ((FruitBlock) state.getBlock()).pick(level, fruit.getFirst(), state);
            picked = age;
            return;
        }
        boolean again = picked >= 0 && fruit.stream().allMatch(p -> level.getBlockState(p).getValue(FruitBlock.STAGE) == FruitBlock.RIPE);
        if (again || age >= LIMIT - 1) {
            check("a sapling grows on its second step", grown >= 0 && grown <= 1);
            check("fruit ripens after its time (tick " + ripe + ")", ripe >= grown + 1199);
            check("fruit passes through every size before ripe", sizes == 0b1111);
            check("picked fruit grows back (" + (again ? age - picked : -1) + " ticks)", again && age - picked >= 1199);
            check("leaves do not decay (" + leaves + " at first)", leaves > 0 && around(level, TIMED, LeavesBlock.class).size() == leaves);
            Later.end(server, level);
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
