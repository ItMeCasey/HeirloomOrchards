package com.itmecasey.heirloomorchards;

import java.util.Optional;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * A recipe of the fruit press or the drying rack, from datapack JSON: so many of an ingredient, for the press a container to
 * catch the liquid, and what comes out. A time of 0 takes the configured one.
 */
public record ProcessRecipe(boolean pressing, Ingredient ingredient, int count, Optional<Ingredient> container,
        ItemStackTemplate result, int time) {
}
