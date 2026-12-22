package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.heirloomorchards.ModInfo;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;

/** Every number about tree growth, editable in the config screen. Times are in game days (24000 ticks). */
public final class Settings {
    public static Supplier<Integer> saplingChance;
    public static Supplier<Double> firstRipenDays;
    public static Supplier<Double> regrowDays;
    public static Supplier<Integer> fruitMin;
    public static Supplier<Integer> fruitMax;
    public static Supplier<Integer> fruitPerPick;
    public static Supplier<Integer> bananaStemHeight;
    public static Supplier<Double> speedPerStar;
    public static Supplier<Double> fruitPerYieldStar;
    public static Supplier<Double> hardinessPerStar;
    public static Supplier<Double> starUpChance;
    public static Supplier<Double> starDownChance;
    public static Supplier<Double> seedChance;
    public static Supplier<Integer> pollinationRange;
    public static Supplier<Double> graftDays;
    public static Supplier<Integer> graftMaxKinds;
    public static Supplier<Double> tapDays;
    public static Supplier<Boolean> climateMatters;
    public static Supplier<Double> wrongClimateFruit;
    public static Supplier<Double> wrongClimateRegrow;
    public static Supplier<Double> youngDays;
    public static Supplier<Double> oldDays;
    public static Supplier<Double> youngRegrow;
    public static Supplier<Double> oldRegrow;
    public static Supplier<Double> primeBonusChance;
    public static Supplier<Integer> oldFlavorStars;
    public static Supplier<Double> dwarfSize;
    public static Supplier<Double> giantSize;
    public static Supplier<Double> dwarfFruit;
    public static Supplier<Double> giantFruit;
    public static Supplier<Double> dwarfRipen;
    public static Supplier<Double> giantRipen;
    public static Supplier<Double> pruneDays;
    public static Supplier<Double> pruneBonusChance;
    public static Supplier<Double> pollinationBonusChance;
    public static Supplier<Double> beeBonusChance;
    public static Supplier<Integer> beeRange;
    public static Supplier<Boolean> blossoms;
    public static Supplier<Double> pressSeconds;
    public static Supplier<Double> dryMinutes;
    public static Supplier<Integer> rackSlots;
    public static Supplier<Boolean> wildTrees;
    public static Supplier<Integer> wildRarity;
    public static Supplier<Integer> ancientRarity;
    public static Supplier<Integer> ancientStars;
    public static Supplier<Double> wildAgeDays;
    public static Supplier<Integer> saplingPrice;
    public static Supplier<Integer> saplingUses;
    public static Supplier<Boolean> particles;
    public static Supplier<Boolean> arcEffects;
    public static Supplier<Boolean> followSeasons;
    static final Map<String, Supplier<Double>> SEASON_RIPEN = new java.util.LinkedHashMap<>();
    static final Map<String, Supplier<Integer>> NUTRITION = new java.util.HashMap<>();
    static final Map<String, Supplier<Double>> SATURATION = new java.util.HashMap<>();
    private static final Map<Species, Supplier<Double>> MIN = new EnumMap<>(Species.class);
    private static final Map<Species, Supplier<Double>> MAX = new EnumMap<>(Species.class);

    private Settings() {
    }

    static void register() {
        var builder = BarelyCoreConfigs.builder(ModInfo.ID, BarelyCoreConfigs.Side.SYNCED, ModInfo.ID + "-server.toml");
        builder.push("growth");
        saplingChance = builder.comment("A sapling in light grows a stage on one in this many random ticks, twice to become a tree (vanilla: 7)")
                .define("saplingChance", 7, 1, 1000);
        firstRipenDays = builder.comment("Days a new tree's fruit takes to ripen").define("firstRipenDays", 4.0, 0.01, 100.0);
        regrowDays = builder.comment("Days picked fruit takes to ripen again").define("regrowDays", 2.0, 0.01, 100.0);
        fruitMin = builder.comment("Fewest fruit on a tree").define("fruitMin", 6, 0, 32);
        fruitMax = builder.comment("Most fruit on a tree").define("fruitMax", 10, 0, 32);
        fruitPerPick = builder.comment("Items from one picked fruit").define("fruitPerPick", 1, 1, 16);
        bananaStemHeight = builder.comment("Blocks of stem under a banana plant's crown").define("bananaStemHeight", 3, 0, 8);
        builder.pop();
        builder.push("traits");
        speedPerStar = builder.comment("How much faster each speed star above the first makes growth and ripening").define("speedPerStar", 0.1, 0.0, 0.24);
        fruitPerYieldStar = builder.comment("Extra fruit on a tree for each yield star above the first, rounded down").define("fruitPerYieldStar", 0.5, 0.0, 8.0);
        hardinessPerStar = builder.comment("Share of the wrong climate penalty each hardiness star above the first removes").define("hardinessPerStar", 0.25, 0.0, 0.25);
        starUpChance = builder.comment("Chance a seed's trait is a star better than the parent's").define("starUpChance", 0.15, 0.0, 1.0);
        starDownChance = builder.comment("Chance a seed's trait is a star worse").define("starDownChance", 0.1, 0.0, 1.0);
        seedChance = builder.comment("Chance that picking a fruit also gives a seeded sapling").define("seedChance", 0.1, 0.0, 1.0);
        pollinationRange = builder.comment("How near a partner tree must be to pollinate, in blocks").define("pollinationRange", 8, 1, 24);
        builder.pop();
        builder.push("grafting");
        graftDays = builder.comment("Days a grafted fruit takes to ripen the first time").define("graftDays", 3.0, 0.01, 100.0);
        graftMaxKinds = builder.comment("Most kinds of fruit one tree can carry").define("graftMaxKinds", 3, 1, 8);
        builder.pop();
        builder.push("tapping");
        tapDays = builder.comment("Days a sap tap takes to fill one step; it takes two to fill").define("tapDays", 0.5, 0.01, 100.0);
        builder.pop();
        builder.push("aging");
        youngDays = builder.comment("A tree younger than this many days is young").define("youngDays", 10.0, 0.0, 10000.0);
        oldDays = builder.comment("A tree older than this many days is old").define("oldDays", 60.0, 0.0, 10000.0);
        youngRegrow = builder.comment("Ripening time multiplier of a young tree").define("youngRegrow", 1.25, 0.1, 10.0);
        oldRegrow = builder.comment("Ripening time multiplier of an old tree").define("oldRegrow", 1.25, 0.1, 10.0);
        primeBonusChance = builder.comment("Chance a tree in its prime gives one more fruit at a picking").define("primeBonusChance", 0.25, 0.0, 1.0);
        oldFlavorStars = builder.comment("Flavor stars an old tree's fruit gains").define("oldFlavorStars", 1, 0, 4);
        builder.pop();
        builder.push("sizes");
        dwarfSize = builder.comment("Size of a tree on a dwarfing rootstock, against a standard one").define("dwarfSize", 0.7, 0.3, 1.0);
        giantSize = builder.comment("Size of a tree on a giant rootstock").define("giantSize", 1.35, 1.0, 2.0);
        dwarfFruit = builder.comment("Fruit on a dwarf tree, against a standard one").define("dwarfFruit", 0.5, 0.0, 4.0);
        giantFruit = builder.comment("Fruit on a giant tree").define("giantFruit", 1.75, 0.0, 4.0);
        dwarfRipen = builder.comment("Ripening time multiplier of a dwarf tree").define("dwarfRipen", 0.75, 0.1, 10.0);
        giantRipen = builder.comment("Ripening time multiplier of a giant tree").define("giantRipen", 1.25, 0.1, 10.0);
        builder.pop();
        builder.push("tending");
        pruneDays = builder.comment("Days pruning a trunk lasts").define("pruneDays", 8.0, 0.01, 1000.0);
        pruneBonusChance = builder.comment("Chance a pruned tree gives one more fruit at a picking").define("pruneBonusChance", 0.5, 0.0, 1.0);
        pollinationBonusChance = builder.comment("Chance a tree with a partner near gives one more fruit at a picking").define("pollinationBonusChance", 0.25, 0.0, 1.0);
        beeBonusChance = builder.comment("Chance a tree with a bee hive or nest near gives one more fruit at a picking").define("beeBonusChance", 0.25, 0.0, 1.0);
        beeRange = builder.comment("How near the hive must be, in blocks").define("beeRange", 8, 1, 24);
        blossoms = builder.comment("Whether leaves over unripe fruit show blossoms").define("blossoms", true);
        builder.pop();
        builder.push("processing");
        pressSeconds = builder.comment("Seconds the fruit press takes for one batch").define("pressSeconds", 10.0, 0.05, 3600.0);
        dryMinutes = builder.comment("Minutes a piece takes to dry on the rack").define("dryMinutes", 5.0, 0.001, 1000.0);
        rackSlots = builder.comment("Pieces one drying rack holds").define("rackSlots", 6, 1, 6);
        builder.pop();
        builder.push("world");
        wildTrees = builder.comment("Whether new chunks grow wild and ancient orchard trees").define("wildTrees", true);
        wildRarity = builder.comment("A wild tree is tried in one of this many chunks").define("wildRarity", 60, 1, 100000);
        ancientRarity = builder.comment("An ancient tree is tried in one of this many chunks").define("ancientRarity", 700, 1, 100000);
        ancientStars = builder.comment("Fewest stars of an ancient tree's traits").define("ancientStars", 3, 1, 5);
        wildAgeDays = builder.comment("Age in days a wild tree starts at; an ancient one starts past oldDays").define("wildAgeDays", 20.0, 0.0, 10000.0);
        builder.pop();
        builder.push("trader");
        saplingPrice = builder.comment("Emeralds the wandering trader asks for a sapling").define("saplingPrice", 5, 1, 64);
        saplingUses = builder.comment("Saplings the trader sells of one kind").define("saplingUses", 4, 1, 64);
        builder.pop();
        builder.push("visuals");
        particles = builder.comment("Whether the press, rack, taps and shaken trees show particles").define("particles", true);
        arcEffects = builder.comment("Use Arc Effects for those, when it is installed").define("arcEffects", true);
        builder.pop();
        builder.push("seasons");
        followSeasons = builder.comment("Follow Serene Seasons' seasons when it is installed").define("followSeasons", true);
        for (String season : new String[] {"spring", "summer", "autumn", "winter"}) {
            SEASON_RIPEN.put(season, builder.comment("Ripening time multiplier in " + season)
                    .define(season + "Ripen", season.equals("winter") ? 2.0 : 1.0, 0.1, 10.0));
        }
        builder.pop();
        builder.push("food");
        for (Foods.Food food : Foods.ALL) {
            builder.push(food.id());
            NUTRITION.put(food.id(), builder.comment("Hunger it restores, in half drumsticks").define(food.id() + "Hunger", food.nutrition(), 0, 20));
            SATURATION.put(food.id(), builder.comment("Saturation it restores").define(food.id() + "Saturation", (double) food.saturation(), 0.0, 40.0));
            builder.pop();
        }
        builder.pop();
        builder.push("climate");
        climateMatters = builder.comment("Whether a tree in the wrong climate does worse").define("climateMatters", true);
        wrongClimateFruit = builder.comment("Share of the fruit a tree bears in the wrong climate").define("wrongClimateFruit", 0.5, 0.0, 1.0);
        wrongClimateRegrow = builder.comment("Ripening time multiplier in the wrong climate").define("wrongClimateRegrow", 1.5, 1.0, 10.0);
        for (Species species : Species.values()) {
            builder.push(species.id());
            MIN.put(species, builder.comment("Coldest biome temperature it likes")
                    .define("minTemperature", (double) Math.round(species.minTemperature * 10) / 10, -1.0, 3.0));
            MAX.put(species, builder.comment("Hottest biome temperature it likes")
                    .define("maxTemperature", (double) Math.round(species.maxTemperature * 10) / 10, -1.0, 3.0));
            builder.pop();
        }
        builder.pop();
        builder.register();
    }

    public static boolean likesClimate(Species species, LevelReader level, BlockPos pos) {
        if (!climateMatters.get()) {
            return true;
        }
        // rounded, so a biome at exactly 0.9 counts as 0.9
        double temperature = Math.round(level.getBiome(pos).value().getBaseTemperature() * 100) / 100.0;
        return temperature >= MIN.get(species).get() && temperature <= MAX.get(species).get();
    }

    static int ticks(double days) {
        return Math.max(1, (int) Math.round(days * 24000));
    }

    /** How much of the normal time a tree with this speed needs. */
    static double speedFactor(Traits traits) {
        return 1 - speedPerStar.get() * (traits.speed() - 1);
    }

    /** How much of the wrong climate penalty still applies to a tree with this hardiness. */
    static double penalty(Traits traits) {
        return Math.max(0, 1 - hardinessPerStar.get() * (traits.hardiness() - 1));
    }

    /** Ripening time at a place: quicker with speed, slower in the wrong climate. */
    static int ripenTicks(double days, Species species, Traits traits, Level level, BlockPos pos) {
        double climate = likesClimate(species, level, pos) ? 1 : 1 + (wrongClimateRegrow.get() - 1) * penalty(traits);
        return ticks(days * climate * speedFactor(traits) * Seasons.ripenFactor(level));
    }
}
