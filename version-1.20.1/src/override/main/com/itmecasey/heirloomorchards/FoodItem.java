package com.itmecasey.heirloomorchards;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** A food whose hunger and saturation are the configured ones. */
public final class FoodItem extends Item {
    private final Foods.Food food;

    public FoodItem(Foods.Food food, Properties properties) {
        super(properties);
        this.food = food;
    }

    public FoodProperties configured() {
        int nutrition = com.itmecasey.heirloomorchards.Settings.NUTRITION.get(food.id()).get();
        float saturation = com.itmecasey.heirloomorchards.Settings.SATURATION.get(food.id()).get().floatValue();
        FoodProperties.Builder how = new FoodProperties.Builder().nutrition(nutrition)
                .saturationMod(saturation / Math.max(1, nutrition * 2.0F));
        if (food.drink()) {
            how.alwaysEat();
        }
        return how.build();
    }

    @SuppressWarnings({"deprecation", "removal"}) // only Forge marks it; Fabric has no other
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        // this version reads the meal from the item, so the configured one is eaten by hand and the stack handled here
        ItemStack empty = getCraftingRemainingItem() == null ? ItemStack.EMPTY : new ItemStack(getCraftingRemainingItem());
        boolean instant = entity instanceof Player player && player.getAbilities().instabuild;
        if (entity instanceof Player player) {
            FoodProperties meal = configured();
            player.getFoodData().eat(meal.getNutrition(), meal.getSaturationModifier());
        }
        // what eating does besides feeding, which the game only does for its own food
        if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
            net.minecraft.advancements.CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
            player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
            if (!food.drink()) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), net.minecraft.sounds.SoundEvents.PLAYER_BURP,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
            }
        }
        entity.gameEvent(net.minecraft.world.level.gameevent.GameEvent.EAT);
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), getEatingSound(), entity.getSoundSource(), 1.0F, 1.0F);
        if (!instant) {
            stack.shrink(1);
        }
        if (!food.drink() || instant || empty.isEmpty()) {
            return stack;
        }
        if (stack.isEmpty()) {
            return empty;
        }
        if (entity instanceof Player player && !player.getInventory().add(empty)) {
            player.drop(empty, false);
        }
        return stack;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return food.drink() ? UseAnim.DRINK : UseAnim.EAT;
    }

    @Override
    public SoundEvent getEatingSound() {
        return food.drink() ? getDrinkingSound() : super.getEatingSound();
    }
}
