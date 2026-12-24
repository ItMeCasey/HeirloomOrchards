package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.OrchardClient;
import com.itmecasey.heirloomorchards.OrchardMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
// core-bypass: see the listener below
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge entry point. Everything goes through Barely Core in {@link OrchardMod} and {@link OrchardClient}. */
@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        OrchardMod.init();
        // core-bypass: Barely Core has no villager trades, which are code on this version
        NeoForge.EVENT_BUS.addListener(Traders::add);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            OrchardClient.init();
        }
    }
}
