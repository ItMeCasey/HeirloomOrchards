package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.heirloomorchards.Settings;
import com.itmecasey.heirloomorchards.Species;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
// core-bypass: Barely Core has no villager trades
import net.neoforged.neoforge.event.village.WandererTradesEvent;

/** The wandering trader sells saplings. */
final class Traders {
    private Traders() {
    }

    // core-bypass: see the import
    static void add(WandererTradesEvent event) {
        for (Species species : Species.values()) {
            event.getGenericTrades().add((trader, random) -> new MerchantOffer(
                    new ItemCost(Items.EMERALD, Settings.saplingPrice.get()),
                    new ItemStack(BuiltInRegistries.ITEM.get(
                            ResourceLocation.fromNamespaceAndPath("heirloomorchards", species.id() + "_sapling"))),
                    Settings.saplingUses.get(), 1, 0.05F));
        }
    }
}
