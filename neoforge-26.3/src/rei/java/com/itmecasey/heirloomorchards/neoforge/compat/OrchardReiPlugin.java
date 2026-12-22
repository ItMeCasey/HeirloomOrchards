package com.itmecasey.heirloomorchards.neoforge.compat;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;

/** REI. REI finds this class by its annotation, so only REI loads it. */
@REIPluginClient
public class OrchardReiPlugin implements REIClientPlugin {
    private static CategoryIdentifier<PageDisplay> id(String name) {
        return CategoryIdentifier.of(Pages.category(name));
    }

    /** For the dev check: opens a category's pages. */
    public static void show(String name) {
        me.shedaniel.rei.api.client.view.ViewSearchBuilder.builder().addCategory(id(name)).open();
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        for (String name : Pages.CATEGORIES) {
            registry.add(new Category(name));
            registry.configure(id(name), config -> config.addWorkstations(EntryStacks.of(Pages.station(name))));
        }
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (Pages.Page page : Pages.all()) {
            registry.add(new PageDisplay(page));
        }
    }

    /** One page as REI sees it. */
    static final class PageDisplay extends BasicDisplay {
        /** These displays never travel, so the serializer only exists because REI asks every display for one. */
        private static final DisplaySerializer<PageDisplay> SERIALIZER = DisplaySerializer.of(
                MapCodec.unit(() -> {
                    throw new UnsupportedOperationException("Heirloom Orchards REI displays are client-side only");
                }),
                StreamCodec.of((buf, display) -> {
                    throw new UnsupportedOperationException("Heirloom Orchards REI displays are client-side only");
                }, buf -> {
                    throw new UnsupportedOperationException("Heirloom Orchards REI displays are client-side only");
                }),
                false);
        private final String category;

        PageDisplay(Pages.Page page) {
            super(page.inputs().stream().map(EntryIngredients::ofItemStacks).toList(),
                    List.of(EntryIngredients.of(page.output())), Optional.of(page.id()));
            this.category = page.category();
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return id(category);
        }

        @Override
        public DisplaySerializer<? extends PageDisplay> getSerializer() {
            return SERIALIZER;
        }
    }

    private static final class Category implements DisplayCategory<PageDisplay> {
        private final String name;

        Category(String name) {
            this.name = name;
        }

        @Override
        public CategoryIdentifier<? extends PageDisplay> getCategoryIdentifier() {
            return id(name);
        }

        @Override
        public Component getTitle() {
            return Pages.title(name);
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(Pages.station(name));
        }

        @Override
        public int getDisplayHeight() {
            return Pages.HEIGHT + 8;
        }

        @Override
        public int getDisplayWidth(PageDisplay display) {
            return Pages.WIDTH + 8;
        }

        @Override
        public List<Widget> setupDisplay(PageDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int ox = bounds.x + 4;
            int oy = bounds.y + 4;
            List<EntryIngredient> inputs = display.getInputEntries();
            for (int i = 0; i < inputs.size(); i++) {
                widgets.add(Widgets.createSlot(new Point(ox + Pages.inputX(i) + 1, oy + Pages.Y + 1)).entries(inputs.get(i)).markInput());
            }
            widgets.add(Widgets.createArrow(new Point(ox + Pages.ARROW_X - 4, oy + Pages.Y)));
            widgets.add(Widgets.createSlot(new Point(ox + Pages.OUTPUT_X + 1, oy + Pages.Y + 1))
                    .entries(display.getOutputEntries().get(0)).markOutput());
            return widgets;
        }
    }
}
