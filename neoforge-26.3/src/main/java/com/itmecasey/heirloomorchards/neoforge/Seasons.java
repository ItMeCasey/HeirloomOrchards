package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import java.lang.reflect.Method;
import java.util.Locale;
import net.minecraft.world.level.Level;

/**
 * The season's hand on ripening. Without Serene Seasons there are no seasons and the factor is 1. With it, its API is read by
 * reflection, so nothing here depends on the mod.
 */
final class Seasons {
    private static Method stateOf;
    private static boolean looked;

    private Seasons() {
    }

    static double ripenFactor(Level level) {
        if (!Settings.followSeasons.get() || !BarelyCoreMods.isLoaded("sereneseasons")) {
            return 1;
        }
        try {
            if (!looked) {
                looked = true;
                stateOf = Class.forName("sereneseasons.api.season.SeasonHelper").getMethod("getSeasonState", Level.class);
            }
            if (stateOf == null) {
                return 1;
            }
            Object state = stateOf.invoke(null, level);
            Method season = Class.forName("sereneseasons.api.season.ISeasonState").getMethod("getSeason");
            String name = String.valueOf(season.invoke(state)).toLowerCase(Locale.ROOT);
            var factor = Settings.SEASON_RIPEN.get(name);
            return factor == null ? 1 : factor.get();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            stateOf = null;
            System.out.println("[heirloomorchards] cannot read the season: " + e);
            return 1;
        }
    }
}
