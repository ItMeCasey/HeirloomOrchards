package com.itmecasey.heirloomorchards.fabric;

import com.itmecasey.heirloomorchards.OrchardClient;
import net.fabricmc.api.ClientModInitializer;

/** Fabric entry point for the client, which runs after {@link FabricEntry}. */
public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        OrchardClient.init();
    }
}
