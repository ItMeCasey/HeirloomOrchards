package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloomorchards.ModInfo;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = ModInfo.ID, dist = Dist.CLIENT)
public final class NeoForgeClientEntry {
    public NeoForgeClientEntry() {
        BarelyCoreClient.configScreen(ModInfo.ID);
        WoodsClient.register();
        HolderRenderers.register();
        // the dev camera tour, only in builds made with -PdevTools
        if (System.getenv("HEIRLOOMORCHARDS_TOUR") != null) {
            try {
                Class.forName("com.itmecasey.heirloomorchards.neoforge.dev.OrchardTour").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("HEIRLOOMORCHARDS_TOUR is set but the tour is not in this build", e);
            }
        }
        // the dev check of the Jade tooltips, only in builds made with -PdevTools
        if (System.getenv("HEIRLOOM_JADE") != null) {
            try {
                Class.forName("com.itmecasey.heirloomorchards.neoforge.dev.JadeTour").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("HEIRLOOM_JADE is set but the check is not in this build", e);
            }
        }
    }
}
