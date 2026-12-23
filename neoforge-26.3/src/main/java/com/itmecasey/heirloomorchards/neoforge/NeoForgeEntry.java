package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.OrchardClient;
import com.itmecasey.heirloomorchards.OrchardMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/** NeoForge entry point. Everything goes through Barely Core in {@link OrchardMod} and {@link OrchardClient}. */
@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        OrchardMod.init();
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            OrchardClient.init();
        }
    }
}
