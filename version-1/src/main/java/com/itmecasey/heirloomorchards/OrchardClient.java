package com.itmecasey.heirloomorchards;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;

/** What every loader runs on the client. */
public final class OrchardClient {
    private OrchardClient() {
    }

    public static void init() {
        BarelyCoreClient.configScreen(ModInfo.ID);
        WoodsClient.register();
        HolderRenderers.register();
        // the dev camera tour and the dev check of the Jade tooltips
        if (System.getenv("HEIRLOOMORCHARDS_TOUR") != null) {
            OrchardMod.dev("OrchardTour", "HEIRLOOMORCHARDS_TOUR");
        }
        if (System.getenv("HEIRLOOM_JADE") != null) {
            OrchardMod.dev("JadeTour", "HEIRLOOM_JADE");
        }
    }
}
