package com.itmecasey.heirloomorchards.neoforge;

import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A recipe of the fruit press or the drying rack, from datapack JSON: so many of an ingredient, for the press a container to
 * catch the liquid, and what comes out. A time of 0 takes the configured one.
 */
public record ProcessRecipe(boolean pressing, Ingredient ingredient, int count, Optional<Ingredient> container,
        ItemStackTemplate result, int time) implements Recipe<ProcessRecipe.Input> {
    public record Input(ItemStack stack) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return stack;
        }

        @Override
        public int size() {
            return 1;
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        return ingredient.test(input.stack()) && input.stack().getCount() >= count;
    }

    @Override
    public ItemStack assemble(Input input) {
        return result.create();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<ProcessRecipe> getSerializer() {
        return pressing ? Processes.PRESSING_SERIALIZER.get() : Processes.DRYING_SERIALIZER.get();
    }

    @Override
    public RecipeType<ProcessRecipe> getType() {
        return pressing ? Processes.PRESSING.get() : Processes.DRYING.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
}
