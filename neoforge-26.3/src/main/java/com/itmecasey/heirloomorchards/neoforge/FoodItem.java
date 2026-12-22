package com.itmecasey.heirloomorchards.neoforge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A food whose hunger and saturation are the configured ones. */
public final class FoodItem extends Item {
    private final Foods.Food food;

    public FoodItem(Foods.Food food, Properties properties) {
        super(properties);
        this.food = food;
    }

    public FoodProperties configured() {
        return new FoodProperties(Settings.NUTRITION.get(food.id()).get(), Settings.SATURATION.get(food.id()).get().floatValue(), food.drink());
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        FoodProperties before = stack.get(DataComponents.FOOD);
        stack.set(DataComponents.FOOD, configured());
        ItemStack result = super.finishUsingItem(stack, level, entity);
        stack.set(DataComponents.FOOD, before);
        return result;
    }
}
