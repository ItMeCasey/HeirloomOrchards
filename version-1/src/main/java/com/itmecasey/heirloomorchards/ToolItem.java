package com.itmecasey.heirloomorchards;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** A tool a recipe uses and hands back, like the nut cracker. */
public final class ToolItem extends Item {
    public ToolItem(Properties properties) {
        super(properties);
    }

    @Override
    // core-bypass: Barely Core has no remainder that is the item itself
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return new ItemStack(this);
    }

    @Override
    // core-bypass: see above
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }
}
