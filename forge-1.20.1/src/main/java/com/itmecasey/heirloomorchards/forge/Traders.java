package com.itmecasey.heirloomorchards.forge;

import com.itmecasey.heirloomorchards.Settings;
import com.itmecasey.heirloomorchards.Species;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
// core-bypass: Barely Core has no villager trades
import net.minecraftforge.event.village.WandererTradesEvent;

/** The wandering trader sells saplings. */
final class Traders {
    private Traders() {
    }

    // core-bypass: see the import
    static void add(WandererTradesEvent event) {
        for (Species species : Species.values()) {
            event.getGenericTrades().add((trader, random) -> new MerchantOffer(
                    new ItemStack(Items.EMERALD, Settings.saplingPrice.get()),
                    new ItemStack(BuiltInRegistries.ITEM.get(
                            new ResourceLocation("heirloomorchards", species.id() + "_sapling"))),
                    Settings.saplingUses.get(), 1, 0.05F));
        }
    }
}
