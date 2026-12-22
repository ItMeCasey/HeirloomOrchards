package com.itmecasey.heirloomorchards.neoforge.compat;

import com.itmecasey.bei.api.BeiPlugin;
import com.itmecasey.bei.api.CardPainter;
import com.itmecasey.bei.api.CustomRecipe;
import com.itmecasey.bei.api.IBeiPlugin;
import com.itmecasey.bei.api.ICategoryRegistration;
import com.itmecasey.bei.api.IRecipeRegistration;
import com.itmecasey.bei.api.RecipeCategory;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Barely Enough Items. BEI finds this class by its annotation, so only BEI loads it. */
@BeiPlugin
public class OrchardBeiPlugin implements IBeiPlugin {
    private final Map<String, RecipeCategory> categories = new HashMap<>();

    @Override
    public void registerCategories(ICategoryRegistration registration) {
        for (String name : Pages.CATEGORIES) {
            RecipeCategory.Builder builder = RecipeCategory.builder(Pages.category(name))
                    .title(Pages.title(name))
                    .station(Pages.station(name))
                    .size(Pages.WIDTH, Pages.HEIGHT);
            for (int i = 0; i < Pages.INPUTS; i++) {
                builder.input(Pages.inputX(i), Pages.Y);
            }
            RecipeCategory category = builder.output(Pages.OUTPUT_X, Pages.Y).painter(new Arrow()).build();
            categories.put(name, category);
            registration.register(category);
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (Pages.Page page : Pages.all()) {
            CustomRecipe.Builder builder = CustomRecipe.builder().id(page.id().toString());
            for (List<ItemStack> input : page.inputs()) {
                builder.input(input);
            }
            registration.add(categories.get(page.category()), builder.output(page.output()).build());
        }
    }

    private static final class Arrow implements CardPainter {
        @Override
        public void paint(GuiGraphicsExtractor g, CustomRecipe recipe, int mouseX, int mouseY) {
            int y = Pages.Y + 8;
            g.fill(Pages.ARROW_X, y, Pages.ARROW_X + 14, y + 2, 0xFF8B8B8B);
            g.fill(Pages.ARROW_X + 14, y - 3, Pages.ARROW_X + 16, y + 5, 0xFF8B8B8B);
        }
    }
}
