package com.itmecasey.heirloomorchards.dev;

import static com.itmecasey.heirloomorchards.dev.SelfTest.Y;
import static com.itmecasey.heirloomorchards.dev.SelfTest.around;
import static com.itmecasey.heirloomorchards.dev.SelfTest.block;
import static com.itmecasey.heirloomorchards.dev.SelfTest.check;
import static com.itmecasey.heirloomorchards.dev.SelfTest.config;

import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.Content;
import com.itmecasey.heirloomorchards.FoodItem;
import com.itmecasey.heirloomorchards.FruitBlock;
import com.itmecasey.heirloomorchards.Growth;
import com.itmecasey.heirloomorchards.OrchardContent;
import com.itmecasey.heirloomorchards.Processes;
import com.itmecasey.heirloomorchards.Species;
import com.itmecasey.heirloomorchards.StationBlock;
import com.itmecasey.heirloomorchards.StationBlockEntity;
import com.itmecasey.heirloomorchards.Tending;
import com.itmecasey.heirloomorchards.Traits;
import com.itmecasey.heirloomorchards.TreeBlockEntity;
import com.itmecasey.heirloomorchards.WildTreeFeature;
import com.itmecasey.heirloomorchards.Woods;
import com.itmecasey.heirloomorchards.SapTapBlock;
import com.itmecasey.heirloomorchards.script.OrchardApi;
import com.itmecasey.heirloomorchards.script.ScriptEvents;
import com.itmecasey.heirloomorchards.script.Scripting;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The checks for aging, sizes, tending, the stations, the wood sets, world generation and the trader. */
final class Later {
    private static final BlockPos PRESS = new BlockPos(96, Y, 112);
    private static final BlockPos RACK = new BlockPos(98, Y, 112);

    private Later() {
    }

    static void start(MinecraftServer server, ServerLevel level) {
        sizes(level);
        ageAndTending(level);
        stations(level);
        hoppers(level);
        pipeRackFill(level);
        drops(level);
        woods(level);
        world(server, level);
        trader(level);
        scripts();
        recipes(server, level);
        food();
    }

    /** Sets a fixed number of fruit and no chance extras, so counts can be told apart. */
    private static void plain(boolean fixed) {
        // the world's biome at the test spot would otherwise decide how many fruit hang
        config("climateMatters", fixed ? false : null);
        for (String name : new String[] {"fruitMin", "fruitMax"}) {
            config(name, fixed ? 8 : null);
        }
        for (String name : new String[] {"primeBonusChance", "pruneBonusChance", "pollinationBonusChance", "beeBonusChance", "seedChance"}) {
            config(name, fixed ? 0.0 : null);
        }
    }

    private static BlockPos soil(ServerLevel level, int x, int z) {
        BlockPos pos = new BlockPos(x, Y, z);
        // a tree left standing by an earlier run of this test would block the new one
        for (BlockPos each : BlockPos.betweenClosed(pos.offset(-9, 0, -9), pos.offset(9, 30, 9))) {
            if (!level.getBlockState(each).isAir()) {
                level.setBlock(each, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
        }
        level.setBlockAndUpdate(pos.below(), Blocks.DIRT.defaultBlockState());
        return pos;
    }

    private static void sizes(ServerLevel level) {
        plain(true);
        int[] leaves = new int[3];
        int[] fruit = new int[3];
        for (int size = 0; size < 3; size++) {
            BlockPos pos = soil(level, size * 20, 112);
            level.setBlockAndUpdate(pos, block("apple_sapling").defaultBlockState());
            TreeBlockEntity sapling = (TreeBlockEntity) level.getBlockEntity(pos);
            sapling.grown(TreeBlockEntity.UNKNOWN, size);
            if (size > 0) {
                String stock = size == TreeBlockEntity.DWARF ? "dwarf_rootstock" : "giant_rootstock";
                check("a sapling on a " + stock + " gives it back", Block.getDrops(level.getBlockState(pos), level, pos, sapling, null, net.minecraft.world.item.ItemStack.EMPTY).stream()
                        .anyMatch(s -> s.is(Content.item(stock))));
            }
            Growth.grow(Species.APPLE, level, pos, level.getRandom());
            leaves[size] = around(level, pos, LeavesBlock.class).size();
            fruit[size] = around(level, pos, FruitBlock.class).size();
        }
        check("dwarf, standard and giant trees differ: leaves " + leaves[1] + "/" + leaves[0] + "/" + leaves[2] + ", fruit " + fruit[1] + "/"
                + fruit[0] + "/" + fruit[2], leaves[1] < leaves[0] && leaves[0] < leaves[2] && fruit[1] == 4 && fruit[0] == 8 && fruit[2] > 8);
    }

    private static void ageAndTending(ServerLevel level) {
        BlockPos pos = soil(level, 64, 112);
        Growth.grow(Species.APPLE, level, pos, level.getRandom(), Traits.WILD);
        List<BlockPos> fruit = around(level, pos, FruitBlock.class);
        BlockPos at = fruit.get(0);
        TreeBlockEntity entity = (TreeBlockEntity) level.getBlockEntity(at);
        FruitBlock kind = (FruitBlock) level.getBlockState(at).getBlock();
        check("a blossom shows over unripe fruit", BuiltInRegistries.BLOCK.getKey(level.getBlockState(at.above()).getBlock()).getPath()
                .equals("apple_blossom_leaves"));
        check("a new tree is young", entity.age(level) == -1);
        long now = level.getGameTime();
        entity.grown(now - 20 * 24000, 0);
        config("primeBonusChance", 1.0);
        check("a tree in its prime bears more", entity.age(level) == 0 && kind.harvest(level, at).get(0).getCount() == 2);
        config("primeBonusChance", 0.0);
        entity.grown(now - 70 * 24000, 0);
        check("an old tree's fruit has more flavor", entity.age(level) == 1
                && kind.harvest(level, at).get(0).getCount() > 0 && com.itmecasey.heirloomorchards.ItemData.flavor(kind.harvest(level, at).get(0)) == 2);
        config("pruneBonusChance", 1.0);
        entity.grown(now - 20 * 24000, 0);
        check("an unpruned tree gives one", kind.harvest(level, at).get(0).getCount() == 1);
        check("shears prune the trunk", Tending.prune(level, pos));
        check("a pruned tree bears more", kind.harvest(level, at).get(0).getCount() == 2);
        config("pruneBonusChance", 0.0);
        config("beeBonusChance", 1.0);
        level.setBlockAndUpdate(pos.offset(4, 0, 0), Blocks.BEE_NEST.defaultBlockState());
        check("a bee nest near brings more fruit", kind.harvest(level, at).get(0).getCount() == 2);
        config("beeBonusChance", 0.0);
        for (BlockPos p : fruit) {
            level.setBlock(p, level.getBlockState(p).setValue(FruitBlock.STAGE, FruitBlock.RIPE), 2);
        }
        int shaken = Tending.shake(level, pos);
        check("shaking drops every ripe fruit (" + shaken + ")", shaken == fruit.size()
                && fruit.stream().allMatch(p -> level.getBlockState(p).getValue(FruitBlock.STAGE) == 0));
        BlockPos leaf = at.above();
        Tending.clip(level, leaf);
        check("shears clip a leaf away", level.getBlockState(leaf).isAir());
        plain(false);
    }

    private static StationBlockEntity station(ServerLevel level, BlockPos pos, String name) {
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, block(name).defaultBlockState());
        return (StationBlockEntity) level.getBlockEntity(pos);
    }

    private static void stations(ServerLevel level) {
        config("pressSeconds", 0.5);
        config("dryMinutes", 0.01);
        StationBlockEntity press = station(level, PRESS, "fruit_press");
        ItemStack pears = new ItemStack(Content.item("pear"), 3);
        com.itmecasey.heirloomorchards.ItemData.flavor(pears, 4);
        check("the press takes fruit", press.put(level, null, pears) && pears.isEmpty()
                && level.getBlockState(PRESS).getValue(StationBlock.STAGE) == 1);
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE, 2);
        check("a bottle starts pressing juice with the fruit's stars", press.put(level, null, bottle) && bottle.getCount() == 1
                && press.making().is(Content.item("pear_juice")) && com.itmecasey.heirloomorchards.ItemData.flavor(press.making()) == 4
                && level.getBlockState(PRESS).getValue(StationBlock.STAGE) == 2);
        check("a busy press takes nothing", !press.put(level, null, new ItemStack(Content.item("pear"))));
        StationBlockEntity rack = station(level, RACK, "drying_rack");
        check("the rack takes plums", rack.put(level, null, new ItemStack(Content.item("plum"), 2))
                && level.getBlockState(RACK).getValue(StationBlock.STAGE) == 1);
    }

    private static final BlockPos HOPPER_PRESS = new BlockPos(96, Y + 1, 124);
    private static final BlockPos HOPPER_RACK = new BlockPos(100, Y + 1, 124);
    private static final BlockPos HOPPER_MAPLE = new BlockPos(104, Y + 1, 124);
    private static final BlockPos HOPPER_RUBBER = new BlockPos(108, Y + 1, 124);

    private static void hopper(ServerLevel level, BlockPos pos, Direction facing, ItemStack... load) {
        level.setBlockAndUpdate(pos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, facing));
        for (int i = 0; i < load.length; i++) {
            ((Container) level.getBlockEntity(pos)).setItem(i, load[i]);
        }
    }

    /** Real hoppers: fed from above and the side, emptied from below. The sprint gives them the time. */
    private static void hoppers(ServerLevel level) {
        for (BlockPos station : new BlockPos[] {HOPPER_PRESS, HOPPER_RACK, HOPPER_MAPLE, HOPPER_RUBBER}) {
            level.setBlockAndUpdate(station.below(2), Blocks.STONE.defaultBlockState());
            hopper(level, station.below(), Direction.DOWN);
        }
        level.setBlockAndUpdate(HOPPER_PRESS, block("fruit_press").defaultBlockState());
        hopper(level, HOPPER_PRESS.above(), Direction.DOWN, new ItemStack(Content.item("pear"), 4));
        hopper(level, HOPPER_PRESS.east(), Direction.WEST, new ItemStack(Items.GLASS_BOTTLE, 2));
        level.setBlockAndUpdate(HOPPER_RACK, block("drying_rack").defaultBlockState());
        hopper(level, HOPPER_RACK.above(), Direction.DOWN, new ItemStack(Content.item("plum"), 3));
        level.setBlockAndUpdate(HOPPER_MAPLE.north(), block("maple_log").defaultBlockState());
        level.setBlockAndUpdate(HOPPER_MAPLE, block("sap_tap").defaultBlockState().setValue(SapTapBlock.STAGE, 2));
        hopper(level, HOPPER_MAPLE.east(), Direction.WEST, new ItemStack(Items.BUCKET));
        level.setBlockAndUpdate(HOPPER_RUBBER.north(), block("rubberwood_log").defaultBlockState());
        level.setBlockAndUpdate(HOPPER_RUBBER, block("sap_tap").defaultBlockState().setValue(SapTapBlock.STAGE, 2));
    }

    private static int held(ServerLevel level, BlockPos pos, net.minecraft.world.item.Item item) {
        return ((Container) level.getBlockEntity(pos)).countItem(item);
    }

    private static void hopperResults(ServerLevel level) {
        int juice = held(level, HOPPER_PRESS.below(), Content.item("pear_juice"));
        check("hoppers run the press and take the juice (" + juice + ")", juice == 2
                && held(level, HOPPER_PRESS.above(), Content.item("pear")) == 0
                && held(level, HOPPER_PRESS.east(), Items.GLASS_BOTTLE) == 0
                && held(level, HOPPER_PRESS.below(), Content.item("pear")) == 0);
        int prunes = held(level, HOPPER_RACK.below(), Content.item("prune"));
        check("hoppers fill the rack and take the dried fruit (" + prunes + ")", prunes == 3
                && held(level, HOPPER_RACK.below(), Content.item("plum")) == 0);
        check("a hopper's bucket fills with sap and comes out below", held(level, HOPPER_MAPLE.below(), Content.item("maple_sap_bucket")) == 1
                && level.getBlockState(HOPPER_MAPLE).getValue(SapTapBlock.STAGE) < 2);
        int resin = held(level, HOPPER_RUBBER.below(), Content.item("rubber_resin"));
        check("a hopper takes one resin from a full rubber tap (" + resin + ")", resin == 1
                && level.getBlockState(HOPPER_RUBBER).getValue(SapTapBlock.STAGE) < 2);
    }

    /** The item capability itself, which is what other mods' pipes use. */
    private static void pipes(ServerLevel level) {
        BlockPos pos = new BlockPos(116, Y, 124);
        StationBlockEntity press = station(level, pos, "fruit_press");
        var side = BarelyCoreTransfers.items(level, pos, Direction.NORTH);
        var below = BarelyCoreTransfers.items(level, pos, Direction.DOWN);
        check("a press offers pipes its sides", side != null && below != null);
        check("a pipe cannot push in from below", below.insert(new ItemStack(Content.item("pear"), 4), false).getCount() == 4);
        check("a pipe cannot push other things in", side.insert(new ItemStack(Items.STICK), false).getCount() == 1);
        int left = side.insert(new ItemStack(Content.item("pear"), 10), false).getCount();
        check("a press takes one batch of fruit ahead (" + left + " left over)", left == 6 && press.contents().get(0).getCount() == 4);
        config("pressSeconds", 600.0);
        side.insert(new ItemStack(Items.GLASS_BOTTLE), false);
        press.setItem(2, new ItemStack(Content.item("pear_juice"), 3));
        ItemStack out = ItemStack.EMPTY;
        for (int slot = 0; slot < below.size(); slot++) {
            ItemStack seen = below.extract(slot, 64, true);
            if (!seen.isEmpty()) {
                out = seen;
            }
        }
        check("a pipe only looking takes nothing", out.getCount() == 3 && press.output().getCount() == 3);
        for (int slot = 0; slot < below.size(); slot++) {
            below.extract(slot, 64, false);
        }
        check("a pipe takes the output from below and no fruit", press.output().isEmpty() && press.contents().get(0).getCount() >= 2);
        level.removeBlock(pos, false);
        config("pressSeconds", null);

    }

    private static final BlockPos PIPE_RACK = new BlockPos(120, Y, 124);

    /** Loaded through the capability before the sprint, so its pieces dry on their own. */
    private static void pipeRackFill(ServerLevel level) {
        StationBlockEntity rack = station(level, PIPE_RACK, "drying_rack");
        var in = BarelyCoreTransfers.items(level, PIPE_RACK, Direction.UP);
        var out = BarelyCoreTransfers.items(level, PIPE_RACK, Direction.DOWN);
        check("a pipe fills the rack, a piece to a slot", in.insert(new ItemStack(Content.item("plum"), 2), false).isEmpty()
                && rack.contents().size() == 2 && rack.contents().get(0).getCount() == 1);
        boolean drying = true;
        for (int slot = 0; slot < out.size(); slot++) {
            drying &= out.extract(slot, 64, false).isEmpty();
        }
        check("a pipe cannot take a piece that is still drying", drying);
    }

    private static void pipeRackEmpty(ServerLevel level) {
        StationBlockEntity rack = (StationBlockEntity) level.getBlockEntity(PIPE_RACK);
        var out = BarelyCoreTransfers.items(level, PIPE_RACK, Direction.DOWN);
        int seen = 0;
        int still = 0;
        int got = 0;
        for (int slot = 0; slot < out.size(); slot++) {
            seen += out.extract(slot, 64, true).getCount();
        }
        for (int slot = 0; slot < out.size(); slot++) {
            still += out.extract(slot, 64, true).getCount();
        }
        for (int slot = 0; slot < out.size(); slot++) {
            got += out.extract(slot, 64, false).getCount();
        }
        check("a pipe takes each dried piece once (" + seen + ", " + still + ", " + got + ")", seen == 2 && still == 2 && got == 2
                && rack.contents().isEmpty());
    }

    private static int count(ServerLevel level, BlockPos pos, ItemStack of) {
        return level.getEntities(Kinds.ITEM, e -> e.getItem().is(of.getItem()) && e.blockPosition().closerThan(pos, 4)).stream()
                .mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static int count(ServerLevel level, BlockPos pos, String item) {
        return count(level, pos, new ItemStack(Content.item(item)));
    }

    /** Breaking the press: a batch under way gives back what went in, not what was being made. */
    private static void brokenPress(ServerLevel level) {
        BlockPos pos = new BlockPos(108, Y, 112);
        config("pressSeconds", 600.0);
        StationBlockEntity press = station(level, pos, "fruit_press");
        press.put(level, null, new ItemStack(Content.item("pear"), 3));
        press.put(level, null, new ItemStack(Items.GLASS_BOTTLE));
        boolean running = !press.making().isEmpty();
        StationBlockEntity loaded = (StationBlockEntity) BlockEntity.loadStatic(pos, level.getBlockState(pos),
                press.saveWithFullMetadata());
        check("a running press saves and loads", loaded != null && loaded.making().is(Content.item("pear_juice")));
        level.removeBlock(pos, false);
        int pears = count(level, pos, "pear");
        int bottles = count(level, pos, new ItemStack(Items.GLASS_BOTTLE));
        check("a press broken mid batch gives its inputs back (" + pears + " pears, " + bottles + " bottles)",
                running && pears == 3 && bottles == 1 && count(level, pos, "pear_juice") == 0);
    }

    /** The ancient logs at an ancient tree's foot give what the plain ones do. */
    /** The loader's stand-in player, found by name so this compiles on every loader. */
    private static net.minecraft.server.level.ServerPlayer fakePlayer(ServerLevel level) {
        String[][] ways = {{"net.neoforged.neoforge.common.util.FakePlayerFactory", "getMinecraft"},
                {"net.minecraftforge.common.util.FakePlayerFactory", "getMinecraft"},
                {"net.fabricmc.fabric.api.entity.FakePlayer", "get"}};
        for (String[] way : ways) {
            try {
                return (net.minecraft.server.level.ServerPlayer) Class.forName(way[0]).getMethod(way[1], ServerLevel.class).invoke(null, level);
            } catch (ClassNotFoundException e) {
                continue;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        // Forge has none any more: a player that is never added to the server does the same here
        return new net.minecraft.server.level.ServerPlayer(level.getServer(), level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "orchard-test"));
    }

    private static void ancientLogs(ServerLevel level) {
        BlockPos pos = new BlockPos(112, Y, 112);
        var player = fakePlayer(level);
        for (String name : new String[] {"cinnamon_log", "ancient_cinnamon_log"}) {
            level.getEntities(Kinds.ITEM, e -> true).forEach(e -> e.discard());
            level.setBlockAndUpdate(pos, block(name).defaultBlockState());
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
            ItemStack axe = new ItemStack(Items.IRON_AXE);
            player.setItemInHand(InteractionHand.MAIN_HAND, axe);
            // the whole right click, as a player's goes, so whatever takes it before the block is in the check
            player.gameMode.useItemOn(player, level, axe, InteractionHand.MAIN_HAND, hit);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            check("an axe on " + name + " strips it and gives bark", count(level, pos, "cinnamon_bark") == 1
                    && level.getBlockState(pos).is(block("stripped_cinnamon_log")));
        }
        for (String wood : new String[] {"maple", "rubberwood"}) {
            BlockPos log = new BlockPos(wood.equals("maple") ? 116 : 120, Y, 112);
            level.setBlockAndUpdate(log, block("ancient_" + wood + "_log").defaultBlockState());
            BlockPos tap = log.south();
            level.setBlockAndUpdate(tap, block("sap_tap").defaultBlockState());
            for (int i = 0; i < 2; i++) {
                level.getBlockState(tap).tick(level, tap, level.getRandom());
            }
            check("a tap on an ancient " + wood + " log fills", level.getBlockState(tap).getValue(SapTapBlock.STAGE) == 2);
            if (wood.equals("rubberwood")) {
                level.getBlockState(tap).use(level, fakePlayer(level), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(tap), Direction.SOUTH, tap, false));
                check("an ancient rubber tree gives resin", count(level, tap, "rubber_resin") == 1
                        && level.getBlockState(tap).getValue(SapTapBlock.STAGE) == 0);
            }
        }
    }

    /** A reload drops that script engine's listeners and nobody else's. */
    private static void scripts() {
        OrchardApi modjs = new OrchardApi("test-modjs");
        int[] heard = new int[2];
        for (int load = 0; load < 2; load++) {
            Scripting.API.reload();
            Scripting.API.on("dry", e -> heard[0]++);
        }
        modjs.on("dry", e -> heard[1]++);
        Scripting.API.on("grow", e -> heard[0]++);
        ScriptEvents.fire("dry");
        check("a KubeJS reload does not stack listeners (" + heard[0] + ")", heard[0] == 1);
        Scripting.API.reload();
        ScriptEvents.fire("dry");
        check("a KubeJS reload keeps ModJS listeners", heard[0] == 1 && heard[1] == 2);
        modjs.reload();
        try {
            Path dir = Files.createTempDirectory("orchards-kube");
            Scripting.writeKubeHelper(dir);
            check("KubeJS gets its global and a reload script", Files.readString(dir.resolve("kubejs/startup_scripts/heirloomorchards.js"))
                    .contains(".API") && Files.readString(dir.resolve("kubejs/server_scripts/heirloomorchards.js")).contains(".reload()"));
        } catch (IOException e) {
            check("KubeJS scripts written: " + e, false);
        }
    }

    static void end(MinecraftServer server, ServerLevel level) {
        StationBlockEntity press = (StationBlockEntity) level.getBlockEntity(PRESS);
        check("the press finishes its batch and keeps the spare pear", press.making().isEmpty() && press.contents().size() == 1
                && press.contents().get(0).getCount() == 1 && level.getBlockState(PRESS).getValue(StationBlock.STAGE) == 1);
        check("juice waits in the press until taken", press.output().is(Content.item("pear_juice")));
        press.take(level, null);
        check("an empty hand takes the juice and leaves the pear", press.output().isEmpty() && press.contents().size() == 1
                && !level.getEntities(Kinds.ITEM, e -> e.getItem().is(Content.item("pear_juice"))).isEmpty());
        check("the plum on the rack is dried", level.getBlockState(RACK).getValue(StationBlock.STAGE) == 2);
        StationBlockEntity rack = (StationBlockEntity) level.getBlockEntity(RACK);
        rack.take(level, null);
        check("an empty hand takes the prune", rack.contents().isEmpty()
                && !level.getEntities(Kinds.ITEM, e -> e.getItem().is(Content.item("prune"))).isEmpty());
        config("pressSeconds", null);
        config("dryMinutes", null);
        level.getEntities(Kinds.ITEM, e -> true).forEach(e -> e.discard());
        hopperResults(level);
        pipes(level);
        pipeRackEmpty(level);
        brokenPress(level);
        ancientLogs(level);
    }

    private static void drops(ServerLevel level) {
        BlockPos pos = new BlockPos(100, Y, 112);
        List<String> missing = new ArrayList<>();
        for (var supplier : Content.BLOCKS) {
            Block block = supplier.get();
            String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
            if (id.endsWith("_leaves") || id.startsWith("hanging_")) {
                continue;
            }
            if (Block.getDrops(block.defaultBlockState(), level, pos, null, null, net.minecraft.world.item.ItemStack.EMPTY).isEmpty() && !id.equals("banana_plant") && !id.equals("banana_stem")) {
                missing.add(id);
            }
        }
        check("every block drops something " + missing, missing.isEmpty());
    }

    private static void woods(ServerLevel level) {
        boolean signs = true;
        boolean boats = true;
        BlockPos pos = new BlockPos(104, Y, 112);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        for (String set : Woods.SETS) {
            for (String kind : new String[] {"_sign", "_hanging_sign"}) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
                level.setBlock(pos, block(set + kind).defaultBlockState(), 2 | 16);
                var entity = level.getBlockEntity(pos);
                signs &= entity != null && entity.getType() == (kind.equals("_sign") ? Woods.SIGN.get() : Woods.HANGING_SIGN.get());
            }
            for (String kind : new String[] {"_boat", "_chest_boat"}) {
                var type = BuiltInRegistries.ENTITY_TYPE.get(com.itmecasey.heirloomorchards.Ids.of(ModInfo.ID, set + kind));
                var boat = type.create(level);
                boats &= boat instanceof net.minecraft.world.entity.vehicle.Boat made
                        && made.getPickResult().is(Content.item(set + kind));
            }
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
        check("every wood's signs keep text", signs);
        check("every wood's boats are boats", boats);
    }

    private static void world(MinecraftServer server, ServerLevel level) {
        BlockPos wild = soil(level, 0, 140);
        boolean grew = new WildTreeFeature(List.of("apple"), false).plant(level, level.getRandom(), wild);
        List<BlockPos> fruit = around(level, wild, FruitBlock.class);
        boolean suited = com.itmecasey.heirloomorchards.Settings.likesClimate(Species.APPLE, level, wild);
        check("a wild tree stands with ripe fruit", !suited || grew && !fruit.isEmpty()
                && fruit.stream().allMatch(p -> level.getBlockState(p).getValue(FruitBlock.STAGE) == FruitBlock.RIPE));
        BlockPos old = soil(level, 30, 140);
        boolean ancient = new WildTreeFeature(List.of("apple"), true).plant(level, level.getRandom(), old);
        List<BlockPos> its = around(level, old, FruitBlock.class);
        TreeBlockEntity first = its.isEmpty() ? null : (TreeBlockEntity) level.getBlockEntity(its.get(0));
        check("an ancient tree is gnarled, giant, old and well bred", !suited || ancient && level.getBlockState(old).is(block("ancient_pomewood_log"))
                && first != null && first.size() == TreeBlockEntity.GIANT && first.age(level) == 1 && first.traits().flavor() >= 3);
        var plains = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        long mine = plains.value().getGenerationSettings().features().stream().flatMap(set -> set.stream())
                .filter(f -> f.unwrapKey().map(k -> k.location().getNamespace().equals(ModInfo.ID)).orElse(false)).count();
        check("plains generate wild and ancient orchard trees (" + mine + ")", mine >= 2);
    }

    private static void trader(ServerLevel level) {
        config("saplingPrice", 7);
        int saplings = 0;
        boolean priced = true;
        for (int i = 0; i < 40; i++) {
            var trader = Kinds.WANDERING_TRADER.create(level);
            for (var offer : trader.getOffers()) {
                if (BuiltInRegistries.ITEM.getKey(offer.getResult().getItem()).getNamespace().equals(ModInfo.ID)) {
                    saplings++;
                    priced &= offer.getBaseCostA().getCount() == 7;
                }
            }
        }
        config("saplingPrice", null);
        check("the wandering trader sells saplings at the configured price (" + saplings + " offers in 40 traders)", saplings > 0 && priced);
    }

    private static void recipes(MinecraftServer server, ServerLevel level) {
        long pressing = Processes.all(server).stream().filter(e -> e.recipe().pressing()).count();
        long drying = Processes.all(server).size() - pressing;
        // with ModJS in the run, run/modjs/server_scripts adds one drying recipe through the HeirloomOrchards global
        boolean scripted = com.itmecasey.barelycore.api.compat.BarelyCoreMods.isLoaded("modjs");
        check("press and rack recipes load (" + pressing + " and " + drying + (scripted ? ", one from a script" : "") + ")",
                pressing == 21 && drying == (scripted ? 12 : 11));
        // every item of the mod comes from a recipe, a press, a rack or the world
        java.util.Set<String> made = new java.util.HashSet<>();
        server.getRecipeManager().getRecipes().forEach(h -> {
            if (h.getId().getNamespace().equals(ModInfo.ID)) {
                made.add(h.getId().getPath());
            }
        });
        check("crafting recipes load (" + made.size() + ")", made.contains("pomewood_planks") && made.contains("maple_syrup")
                && made.contains("shelled_walnut") && made.contains("rubber") && made.contains("cinnamon_hanging_sign"));
        ItemStack cracker = new ItemStack(Content.item("nut_cracker"));
        var input = new net.minecraft.world.inventory.TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {
            public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int slot) {
                return ItemStack.EMPTY;
            }

            public boolean stillValid(net.minecraft.world.entity.player.Player player) {
                return false;
            }
        }, 2, 1);
        input.setItem(0, new ItemStack(Content.item("walnut")));
        input.setItem(1, cracker);
        var crack = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        check("the nut cracker shells a walnut and stays", crack.isPresent()
                && crack.get().assemble(input, level.registryAccess()).is(Content.item("shelled_walnut"))
                && crack.get().getRemainingItems(input).stream().anyMatch(s -> s.is(Content.item("nut_cracker"))));
    }

    private static void food() {
        FoodItem juice = (FoodItem) Content.item("apple_juice");
        config("apple_juiceHunger", 6);
        check("food values follow the config", juice.configured().getNutrition() == 6);
        config("apple_juiceHunger", null);
        check("a drink is a drink: " + juice.configured().getNutrition(), juice.configured().getNutrition() == 2
                && juice.configured().canAlwaysEat());
    }
}
