package com.itmecasey.heirloomorchards.compat;

import com.itmecasey.heirloomorchards.ModInfo;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** JEI. JEI finds this class by its annotation, so only JEI loads it. */
@JeiPlugin
public class OrchardJeiPlugin implements IModPlugin {
    private static final Map<String, IRecipeType<Pages.Page>> TYPES = new LinkedHashMap<>();

    private static mezz.jei.api.runtime.IJeiRuntime runtime;

    @Override
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    /** For the dev check: opens a category's pages. */
    @SuppressWarnings({"deprecation", "removal"}) // JEI's replacement does not exist on 26.1 and 26.2
    public static void show(String name) {
        runtime.getRecipesGui().showTypes(List.of(TYPES.get(name)));
    }

    static {
        for (String name : Pages.CATEGORIES) {
            TYPES.put(name, IRecipeType.create(Pages.category(name), Pages.Page.class));
        }
    }

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(ModInfo.ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        TYPES.keySet().forEach(name -> registration.addRecipeCategories(new Category(name, registration.getJeiHelpers().getGuiHelper())));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<Pages.Page> pages = Pages.all();
        TYPES.forEach((name, type) -> registration.addRecipes(type, pages.stream().filter(p -> p.category().equals(name)).toList()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        TYPES.forEach((name, type) -> registration.addCraftingStation(type, Pages.station(name).getItem()));
    }

    private static final class Category implements IRecipeCategory<Pages.Page> {
        private final String name;
        private final IDrawable icon;

        Category(String name, IGuiHelper gui) {
            this.name = name;
            this.icon = gui.createDrawableItemStack(Pages.station(name));
        }

        @Override
        public IRecipeType<Pages.Page> getRecipeType() {
            return TYPES.get(name);
        }

        @Override
        public Component getTitle() {
            return Pages.title(name);
        }

        @Override
        public int getWidth() {
            return Pages.WIDTH;
        }

        @Override
        public int getHeight() {
            return Pages.HEIGHT;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Pages.Page page, IFocusGroup focuses) {
            for (int i = 0; i < page.inputs().size(); i++) {
                builder.addInputSlot(Pages.inputX(i) + 1, Pages.Y + 1).setStandardSlotBackground().addItemStacks(page.inputs().get(i));
            }
            builder.addOutputSlot(Pages.OUTPUT_X + 1, Pages.Y + 1).setStandardSlotBackground().add(page.output());
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, Pages.Page page, IFocusGroup focuses) {
            builder.addRecipeArrowWidget().setPosition(Pages.ARROW_X - 4, Pages.Y);
        }

        @Override
        public Identifier getIdentifier(Pages.Page page) {
            return page.id();
        }
    }
}
