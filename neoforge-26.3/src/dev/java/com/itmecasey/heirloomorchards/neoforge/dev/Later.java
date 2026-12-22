package com.itmecasey.heirloomorchards.neoforge.dev;

import static com.itmecasey.heirloomorchards.neoforge.dev.SelfTest.Y;
import static com.itmecasey.heirloomorchards.neoforge.dev.SelfTest.around;
import static com.itmecasey.heirloomorchards.neoforge.dev.SelfTest.block;
import static com.itmecasey.heirloomorchards.neoforge.dev.SelfTest.check;
import static com.itmecasey.heirloomorchards.neoforge.dev.SelfTest.config;

import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.neoforge.Content;
import com.itmecasey.heirloomorchards.neoforge.FoodItem;
import com.itmecasey.heirloomorchards.neoforge.FruitBlock;
import com.itmecasey.heirloomorchards.neoforge.Growth;
import com.itmecasey.heirloomorchards.neoforge.OrchardContent;
import com.itmecasey.heirloomorchards.neoforge.Processes;
import com.itmecasey.heirloomorchards.neoforge.Species;
import com.itmecasey.heirloomorchards.neoforge.StationBlock;
import com.itmecasey.heirloomorchards.neoforge.StationBlockEntity;
import com.itmecasey.heirloomorchards.neoforge.Tending;
import com.itmecasey.heirloomorchards.neoforge.Traits;
import com.itmecasey.heirloomorchards.neoforge.TreeBlockEntity;
import com.itmecasey.heirloomorchards.neoforge.WildTreeFeature;
import com.itmecasey.heirloomorchards.neoforge.Woods;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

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
        drops(level);
        woods(level);
        world(server, level);
        trader(level);
        recipes(server, level);
        food();
    }

    /** Sets a fixed number of fruit and no chance extras, so counts can be told apart. */
    private static void plain(boolean fixed) {
        for (String name : new String[] {"fruitMin", "fruitMax"}) {
            config(name, fixed ? 8 : null);
        }
        for (String name : new String[] {"primeBonusChance", "pruneBonusChance", "pollinationBonusChance", "beeBonusChance", "seedChance"}) {
            config(name, fixed ? 0.0 : null);
        }
    }

    private static BlockPos soil(ServerLevel level, int x, int z) {
        BlockPos pos = new BlockPos(x, Y, z);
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
                check("a sapling on a " + stock + " gives it back", Block.getDrops(level.getBlockState(pos), level, pos, sapling).stream()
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
        BlockPos at = fruit.getFirst();
        TreeBlockEntity entity = (TreeBlockEntity) level.getBlockEntity(at);
        FruitBlock kind = (FruitBlock) level.getBlockState(at).getBlock();
        check("a blossom shows over unripe fruit", BuiltInRegistries.BLOCK.getKey(level.getBlockState(at.above()).getBlock()).getPath()
                .equals("apple_blossom_leaves"));
        check("a new tree is young", entity.age(level) == -1);
        long now = level.getGameTime();
        entity.grown(now - 20 * 24000, 0);
        config("primeBonusChance", 1.0);
        check("a tree in its prime bears more", entity.age(level) == 0 && kind.harvest(level, at).getFirst().getCount() == 2);
        config("primeBonusChance", 0.0);
        entity.grown(now - 70 * 24000, 0);
        check("an old tree's fruit has more flavor", entity.age(level) == 1
                && kind.harvest(level, at).getFirst().getOrDefault(OrchardContent.FLAVOR.get(), 1) == 2);
        config("pruneBonusChance", 1.0);
        entity.grown(now - 20 * 24000, 0);
        check("an unpruned tree gives one", kind.harvest(level, at).getFirst().getCount() == 1);
        check("shears prune the trunk", Tending.prune(level, pos));
        check("a pruned tree bears more", kind.harvest(level, at).getFirst().getCount() == 2);
        config("pruneBonusChance", 0.0);
        config("beeBonusChance", 1.0);
        level.setBlockAndUpdate(pos.offset(4, 0, 0), Blocks.BEE_NEST.defaultBlockState());
        check("a bee nest near brings more fruit", kind.harvest(level, at).getFirst().getCount() == 2);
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
        pears.set(OrchardContent.FLAVOR.get(), 4);
        check("the press takes fruit", press.put(level, null, pears) && pears.isEmpty()
                && level.getBlockState(PRESS).getValue(StationBlock.STAGE) == 1);
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE, 2);
        check("a bottle starts pressing juice with the fruit's stars", press.put(level, null, bottle) && bottle.getCount() == 1
                && press.making().is(Content.item("pear_juice")) && press.making().getOrDefault(OrchardContent.FLAVOR.get(), 1) == 4
                && level.getBlockState(PRESS).getValue(StationBlock.STAGE) == 2);
        check("a busy press takes nothing", !press.put(level, null, new ItemStack(Content.item("pear"))));
        StationBlockEntity rack = station(level, RACK, "drying_rack");
        check("the rack takes plums", rack.put(level, null, new ItemStack(Content.item("plum"), 2))
                && level.getBlockState(RACK).getValue(StationBlock.STAGE) == 1);
    }

    static void end(MinecraftServer server, ServerLevel level) {
        StationBlockEntity press = (StationBlockEntity) level.getBlockEntity(PRESS);
        check("the press finishes its batch and keeps the spare pear", press.making().isEmpty() && press.contents().size() == 1
                && press.contents().getFirst().getCount() == 1 && level.getBlockState(PRESS).getValue(StationBlock.STAGE) == 1);
        check("juice drops from the press", !level.getEntities(EntityTypes.ITEM, e -> e.getItem().is(Content.item("pear_juice"))).isEmpty());
        check("the plum on the rack is dried", level.getBlockState(RACK).getValue(StationBlock.STAGE) == 2);
        StationBlockEntity rack = (StationBlockEntity) level.getBlockEntity(RACK);
        rack.take(level, null);
        check("an empty hand takes the prune", rack.contents().isEmpty()
                && !level.getEntities(EntityTypes.ITEM, e -> e.getItem().is(Content.item("prune"))).isEmpty());
        config("pressSeconds", null);
        config("dryMinutes", null);
        level.getEntities(EntityTypes.ITEM, e -> true).forEach(e -> e.discard());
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
            if (Block.getDrops(block.defaultBlockState(), level, pos, null).isEmpty() && !id.equals("banana_plant") && !id.equals("banana_stem")) {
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
                var type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath(ModInfo.ID, set + kind));
                var boat = type.create(level, EntitySpawnReason.COMMAND);
                boats &= boat instanceof net.minecraft.world.entity.vehicle.boat.AbstractBoat made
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
        boolean suited = com.itmecasey.heirloomorchards.neoforge.Settings.likesClimate(Species.APPLE, level, wild);
        check("a wild tree stands with ripe fruit", !suited || grew && !fruit.isEmpty()
                && fruit.stream().allMatch(p -> level.getBlockState(p).getValue(FruitBlock.STAGE) == FruitBlock.RIPE));
        BlockPos old = soil(level, 30, 140);
        boolean ancient = new WildTreeFeature(List.of("apple"), true).plant(level, level.getRandom(), old);
        List<BlockPos> its = around(level, old, FruitBlock.class);
        TreeBlockEntity first = its.isEmpty() ? null : (TreeBlockEntity) level.getBlockEntity(its.getFirst());
        check("an ancient tree is gnarled, giant, old and well bred", !suited || ancient && level.getBlockState(old).is(block("ancient_pomewood_log"))
                && first != null && first.size() == TreeBlockEntity.GIANT && first.age(level) == 1 && first.traits().flavor() >= 3);
        var plains = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        long mine = plains.value().getGenerationSettings().features().stream().flatMap(set -> set.stream())
                .filter(f -> f.unwrapKey().map(k -> k.identifier().getNamespace().equals(ModInfo.ID)).orElse(false)).count();
        check("plains generate wild and ancient orchard trees (" + mine + ")", mine >= 2);
    }

    private static void trader(ServerLevel level) {
        config("saplingPrice", 7);
        int saplings = 0;
        boolean priced = true;
        for (int i = 0; i < 40; i++) {
            var trader = EntityTypes.WANDERING_TRADER.create(level, EntitySpawnReason.COMMAND);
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
            if (h.id().identifier().getNamespace().equals(ModInfo.ID)) {
                made.add(h.id().identifier().getPath());
            }
        });
        check("crafting recipes load (" + made.size() + ")", made.contains("pomewood_planks") && made.contains("maple_syrup")
                && made.contains("shelled_walnut") && made.contains("rubber") && made.contains("cinnamon_hanging_sign"));
        ItemStack cracker = new ItemStack(Content.item("nut_cracker"));
        CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(Content.item("walnut")), cracker));
        var crack = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        check("the nut cracker shells a walnut and stays", crack.isPresent()
                && crack.get().value().assemble(input).is(Content.item("shelled_walnut"))
                && crack.get().value().getRemainingItems(input).stream().anyMatch(s -> s.is(Content.item("nut_cracker"))));
    }

    private static void food() {
        FoodItem juice = (FoodItem) Content.item("apple_juice");
        config("apple_juiceHunger", 6);
        check("food values follow the config", juice.configured().nutrition() == 6);
        config("apple_juiceHunger", null);
        check("a drink is a drink: " + juice.configured().nutrition(), juice.configured().nutrition() == 2
                && juice.configured().canAlwaysEat());
    }
}
