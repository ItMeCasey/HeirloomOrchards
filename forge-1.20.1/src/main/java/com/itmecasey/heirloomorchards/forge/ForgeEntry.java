package com.itmecasey.heirloomorchards.forge;

import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.OrchardClient;
import com.itmecasey.heirloomorchards.OrchardMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
// core-bypass: see the listener below
import net.minecraftforge.common.MinecraftForge;

/** Forge entry point. Everything goes through Barely Core in {@link OrchardMod} and {@link OrchardClient}. */
@Mod(ModInfo.ID)
public final class ForgeEntry {
    public ForgeEntry() {
        OrchardMod.init();
        // core-bypass: Barely Core has no villager trades, which are code on this version
        MinecraftForge.EVENT_BUS.addListener(Traders::add);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            OrchardClient.init();
        }
    }
}
