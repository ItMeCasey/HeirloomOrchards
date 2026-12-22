package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.heirloomorchards.ModInfo;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Every number about tree growth, editable in the config screen. Times are in game days (24000 ticks). */
public final class Settings {
    public static Supplier<Integer> saplingChance;
    public static Supplier<Double> firstRipenDays;
    public static Supplier<Double> regrowDays;
    public static Supplier<Integer> fruitMin;
    public static Supplier<Integer> fruitMax;
    public static Supplier<Integer> fruitPerPick;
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

    public static boolean likesClimate(Species species, Level level, BlockPos pos) {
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
        return ticks(days * climate * speedFactor(traits));
    }
}
