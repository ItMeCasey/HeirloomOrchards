package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;

/** The press, rack and sap tap show what they hold. */
final class HolderRenderers {
    private HolderRenderers() {
    }

    static void register() {
        BarelyCoreClient.blockEntityRenderer(() -> OrchardContent.STATION.get(), StationRenderer::new);
        BarelyCoreClient.blockEntityRenderer(() -> OrchardContent.SAP_TAP.get(), SapTapRenderer::new);
    }
}
