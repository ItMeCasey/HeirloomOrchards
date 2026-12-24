package com.itmecasey.heirloomorchards.fabric;

import com.itmecasey.heirloomorchards.OrchardMod;
import com.itmecasey.heirloomorchards.Settings;
import com.itmecasey.heirloomorchards.Species;
import net.fabricmc.api.ModInitializer;
// core-bypass: Barely Core has no villager trades
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/** Fabric entry point. Nearly everything goes through Barely Core in {@link OrchardMod}. */
public final class FabricHeirloomOrchards implements ModInitializer {
    @Override
    public void onInitialize() {
        OrchardMod.init();
        WildSpawns.add();
        // the wandering trader sells saplings
        // core-bypass: see the import
        TradeOfferHelper.registerWanderingTraderOffers(1, offers -> {
            for (Species species : Species.values()) {
                offers.add((trader, random) -> new MerchantOffer(new ItemCost(Items.EMERALD, Settings.saplingPrice.get()),
                        new ItemStack(BuiltInRegistries.ITEM.get(
                                ResourceLocation.fromNamespaceAndPath("heirloomorchards", species.id() + "_sapling"))),
                        Settings.saplingUses.get(), 1, 0.05F));
            }
        });
    }
}
