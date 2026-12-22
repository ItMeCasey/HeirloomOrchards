package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.heirloomorchards.ModInfo;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/** Every number about tree growth, editable in the config screen. Times are in game days (24000 ticks). */
public final class Settings {
    public static Supplier<Double> saplingDaysMin;
    public static Supplier<Double> saplingDaysMax;
    public static Supplier<Double> firstRipenDays;
    public static Supplier<Double> regrowDays;
    public static Supplier<Integer> fruitMin;
    public static Supplier<Integer> fruitMax;
    public static Supplier<Integer> fruitPerPick;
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
        saplingDaysMin = builder.comment("Fewest days from sapling to tree").define("saplingDaysMin", 3.0, 0.01, 100.0);
        saplingDaysMax = builder.comment("Most days from sapling to tree").define("saplingDaysMax", 4.0, 0.01, 100.0);
        firstRipenDays = builder.comment("Days a new tree's fruit takes to ripen").define("firstRipenDays", 1.0, 0.01, 100.0);
        regrowDays = builder.comment("Days picked fruit takes to ripen again").define("regrowDays", 2.0, 0.01, 100.0);
        fruitMin = builder.comment("Fewest fruit on a tree").define("fruitMin", 3, 0, 32);
        fruitMax = builder.comment("Most fruit on a tree").define("fruitMax", 5, 0, 32);
        fruitPerPick = builder.comment("Items from one picked fruit").define("fruitPerPick", 1, 1, 16);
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

    static int saplingTicks(RandomSource random) {
        double min = saplingDaysMin.get();
        return ticks(min + random.nextDouble() * Math.max(0, saplingDaysMax.get() - min));
    }

    /** Ripening time at a place, slower in the wrong climate. */
    static int ripenTicks(double days, Species species, Level level, BlockPos pos) {
        return ticks(days * (likesClimate(species, level, pos) ? 1 : wrongClimateRegrow.get()));
    }
}
