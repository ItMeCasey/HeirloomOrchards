package com.itmecasey.heirloomorchards.compat;

import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.Content;
import com.itmecasey.heirloomorchards.ProcessRecipe;
import com.itmecasey.heirloomorchards.Processes;
import com.itmecasey.heirloomorchards.Species;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What the recipe viewers show: the press, the rack, and what the trees give. All three viewers draw these the same way. */
public final class Pages {
    public static final String PRESSING = "pressing";
    public static final String DRYING = "drying";
    public static final String HARVEST = "harvest";
    public static final String[] CATEGORIES = {PRESSING, DRYING, HARVEST};
    public static final int WIDTH = 112;
    public static final int HEIGHT = 28;
    public static final int INPUTS = 3;
    public static final int ARROW_X = 68;
    public static final int OUTPUT_X = 90;
    public static final int Y = 5;

    public record Page(String category, Identifier id, List<List<ItemStack>> inputs, ItemStack output) {
    }

    private Pages() {
    }

    public static int inputX(int i) {
        return 2 + i * 20;
    }

    public static Identifier category(String name) {
        return Identifier.fromNamespaceAndPath(ModInfo.ID, name);
    }

    public static Component title(String name) {
        return Component.translatable("recipe." + ModInfo.ID + "." + name);
    }

    public static ItemStack station(String category) {
        return stack(category.equals(PRESSING) ? "fruit_press" : category.equals(DRYING) ? "drying_rack" : "grafting_knife");
    }

    private static ItemStack stack(String name) {
        return new ItemStack(Content.item(name));
    }

    private static List<ItemStack> one(String name) {
        return List.of(stack(name));
    }

    /** A wood's log and the ancient one, which gives the same. */
    private static List<ItemStack> logs(String wood) {
        return List.of(stack(wood + "_log"), stack("ancient_" + wood + "_log"));
    }

    @SuppressWarnings({"deprecation", "removal"}) // no other call lists an ingredient's items
    public static List<Page> all() {
        List<Page> pages = new ArrayList<>();
        for (Processes.Entry entry : Processes.received()) {
            ProcessRecipe recipe = entry.recipe();
            List<List<ItemStack>> inputs = new ArrayList<>();
            inputs.add(recipe.ingredient().items().map(item -> new ItemStack(item.value(), recipe.count())).toList());
            recipe.container().ifPresent(c -> inputs.add(c.items().map(item -> new ItemStack(item.value())).toList()));
            pages.add(new Page(recipe.pressing() ? PRESSING : DRYING, entry.id(), inputs, recipe.result().create()));
        }
        for (Species species : Species.values()) {
            for (Species.Fruit fruit : species.fruits()) {
                pages.add(harvest("pick/" + fruit.block(), List.of(one(species.id() + "_sapling")), stack(fruit.item())));
            }
            if (species != Species.BANANA) {
                pages.add(harvest("leaves/" + species.id(), List.of(one(species.id() + "_leaves")), stack(species.id() + "_sapling")));
            }
        }
        List<ItemStack> axes = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.AXES).forEach(item -> axes.add(new ItemStack(item.value())));
        pages.add(harvest("cinnamon_bark", List.of(logs("cinnamon"), axes), stack("cinnamon_bark")));
        pages.add(harvest("maple_sap", List.of(logs("maple"), one("sap_tap"), List.of(new ItemStack(Items.BUCKET))),
                stack("maple_sap_bucket")));
        pages.add(harvest("rubber_resin", List.of(logs("rubberwood"), one("sap_tap")), stack("rubber_resin")));
        return pages;
    }

    private static Page harvest(String path, List<List<ItemStack>> inputs, ItemStack output) {
        return new Page(HARVEST, category(HARVEST + "/" + path), inputs, output);
    }
}
