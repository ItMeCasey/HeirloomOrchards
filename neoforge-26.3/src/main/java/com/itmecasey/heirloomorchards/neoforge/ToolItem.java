package com.itmecasey.heirloomorchards.neoforge;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStackTemplate;

/** A tool a recipe uses and hands back, like the nut cracker. */
public final class ToolItem extends Item {
    public ToolItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStackTemplate getCraftingRemainder(ItemInstance stack) {
        return new ItemStackTemplate(this);
    }
}
