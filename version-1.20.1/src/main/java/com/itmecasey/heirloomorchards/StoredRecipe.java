package com.itmecasey.heirloomorchards;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** A {@link ProcessRecipe} as this version's recipe manager holds it. */
record StoredRecipe(ResourceLocation id, ProcessRecipe recipe) implements Recipe<Container> {
    @Override
    public boolean matches(Container input, Level level) {
        return recipe.ingredient().test(input.getItem(0)) && input.getItem(0).getCount() >= recipe.count();
    }

    @Override
    public ItemStack assemble(Container input, RegistryAccess registries) {
        return recipe.result().create();
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return recipe.result().create();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<StoredRecipe> getSerializer() {
        return recipe.pressing() ? Processes.PRESSING_SERIALIZER.get() : Processes.DRYING_SERIALIZER.get();
    }

    @Override
    public RecipeType<StoredRecipe> getType() {
        return recipe.pressing() ? Processes.PRESSING.get() : Processes.DRYING.get();
    }
}
