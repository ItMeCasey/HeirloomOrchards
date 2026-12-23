package com.itmecasey.heirloomorchards.fabric;

import com.itmecasey.heirloomorchards.OrchardMod;
import net.fabricmc.api.ModInitializer;

/** Fabric entry point for both sides. Everything goes through Barely Core in {@link OrchardMod}. */
public final class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        OrchardMod.init();
        WildSpawns.add();
    }
}
