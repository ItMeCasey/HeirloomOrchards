package com.itmecasey.heirloomorchards.fabric;

import com.itmecasey.heirloomorchards.OrchardClient;
import net.fabricmc.api.ClientModInitializer;

/** Fabric client entry point. */
public final class FabricHeirloomOrchardsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SeeThrough.register();
        OrchardClient.init();
    }
}
