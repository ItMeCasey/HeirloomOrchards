package com.itmecasey.heirloomorchards;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** What this mod keeps on an item: traits, flavor stars, a graft and the lines that name them. Components here. */
public final class ItemData {
    private ItemData() {
    }

    public static Traits traits(ItemStack stack) {
        return stack.getOrDefault(OrchardContent.TRAITS.get(), Traits.WILD);
    }

    public static void traits(ItemStack stack, Traits traits) {
        stack.set(OrchardContent.TRAITS.get(), traits);
    }

    public static int flavor(ItemStack stack) {
        return stack.getOrDefault(OrchardContent.FLAVOR.get(), 1);
    }

    public static void flavor(ItemStack stack, int stars) {
        stack.set(OrchardContent.FLAVOR.get(), stars);
    }

    /** The fruit a cutting carries, or null. */
    public static Graft graft(ItemStack stack) {
        return stack.get(OrchardContent.GRAFT.get());
    }

    public static void graft(ItemStack stack, Graft graft) {
        stack.set(OrchardContent.GRAFT.get(), graft);
    }

    public static void lore(ItemStack stack, List<Component> lines) {
        stack.set(DataComponents.LORE, new ItemLore(lines));
    }
}
