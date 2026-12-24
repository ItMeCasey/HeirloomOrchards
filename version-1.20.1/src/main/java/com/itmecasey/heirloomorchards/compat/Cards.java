package com.itmecasey.heirloomorchards.compat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** The pages as JEI, REI and EMI draw them: one shape for the three, with no viewer classes here. */
public final class Cards {
    /** One category and the item that stands for it. */
    public record Kind(ResourceLocation id, Component title, ItemStack station) {
    }

    public record Card(ResourceLocation kind, ResourceLocation id, List<List<ItemStack>> inputs, List<ItemStack> outputs, Component note) {
    }

    private Cards() {
    }

    public static final int WIDTH = Pages.WIDTH;
    public static final int HEIGHT = Pages.HEIGHT;
    public static final int ARROW_X = Pages.ARROW_X;
    public static final int ARROW_Y = Pages.Y;
    public static final int NOTE_Y = 0;

    public static int inputX(int i) {
        return Pages.inputX(i);
    }

    public static int inputY(int i) {
        return Pages.Y;
    }

    public static int outputX(int i) {
        return Pages.OUTPUT_X;
    }

    public static int outputY(int i) {
        return Pages.Y;
    }

    public static List<Kind> kinds() {
        List<Kind> kinds = new ArrayList<>();
        for (String name : Pages.CATEGORIES) {
            kinds.add(new Kind(Pages.category(name), Pages.title(name), Pages.station(name)));
        }
        return kinds;
    }

    public static List<Card> cards() {
        return Pages.all().stream().map(page -> new Card(Pages.category(page.category()), page.id(), page.inputs(),
                List.of(page.output()), Component.empty())).toList();
    }
}
