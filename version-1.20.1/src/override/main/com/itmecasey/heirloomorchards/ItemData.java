package com.itmecasey.heirloomorchards;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** What this mod keeps on an item: traits, flavor stars, a graft and the lines that name them. Item tags here. */
public final class ItemData {
    private static final String TRAITS = "heirloomorchards:traits";
    private static final String FLAVOR = "heirloomorchards:flavor";
    private static final String GRAFT = "heirloomorchards:graft";

    private ItemData() {
    }

    public static Traits traits(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(TRAITS) ? Traits.WILD
                : Traits.CODEC.parse(NbtOps.INSTANCE, tag.get(TRAITS)).result().orElse(Traits.WILD);
    }

    public static void traits(ItemStack stack, Traits traits) {
        Traits.CODEC.encodeStart(NbtOps.INSTANCE, traits).result().ifPresent(made -> stack.getOrCreateTag().put(TRAITS, made));
    }

    public static int flavor(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(FLAVOR) ? 1 : tag.getInt(FLAVOR);
    }

    public static void flavor(ItemStack stack, int stars) {
        stack.getOrCreateTag().putInt(FLAVOR, stars);
    }

    /** The fruit a cutting carries, or null. */
    public static Graft graft(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(GRAFT) ? null : new Graft(tag.getString(GRAFT));
    }

    public static void graft(ItemStack stack, Graft graft) {
        stack.getOrCreateTag().putString(GRAFT, graft.fruit());
    }

    public static void lore(ItemStack stack, List<Component> lines) {
        ListTag lore = new ListTag();
        lines.forEach(line -> lore.add(StringTag.valueOf(Component.Serializer.toJson(line))));
        stack.getOrCreateTagElement("display").put("Lore", lore);
    }
}
