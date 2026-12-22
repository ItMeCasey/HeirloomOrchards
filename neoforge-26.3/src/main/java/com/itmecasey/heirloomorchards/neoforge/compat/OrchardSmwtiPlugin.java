package com.itmecasey.heirloomorchards.neoforge.compat;

import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.neoforge.FruitBlock;
import com.itmecasey.heirloomorchards.neoforge.StationBlockEntity;
import com.itmecasey.heirloomorchards.neoforge.TreeBlockEntity;
import com.itmecasey.smwti.api.CommonRegistration;
import com.itmecasey.smwti.api.ISmwtiPlugin;
import com.itmecasey.smwti.api.SmwtiPlugin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Show Me What This Is finds this by its annotation, so nothing here loads without it. */
@SmwtiPlugin
public class OrchardSmwtiPlugin implements ISmwtiPlugin {
    @Override
    public void register(CommonRegistration registration) {
        registration.serverBlock((tooltip, level, pos, entity, detailed) -> {
            if (entity instanceof TreeBlockEntity tree) {
                if (level.getBlockState(pos).getBlock() instanceof FruitBlock) {
                    boolean ripe = level.getBlockState(pos).getValue(FruitBlock.STAGE) == FruitBlock.RIPE;
                    tooltip.add(line(ripe ? "ripe" : "unripe"));
                    int age = tree.age(level);
                    tooltip.add(line(age < 0 ? "young" : age > 0 ? "old" : "prime"));
                }
                var traits = tree.traits();
                tooltip.add(stars("yield", traits.yield()));
                tooltip.add(stars("speed", traits.speed()));
                tooltip.add(stars("flavor", traits.flavor()));
                tooltip.add(stars("hardiness", traits.hardiness()));
            } else if (entity instanceof StationBlockEntity station) {
                for (ItemStack stack : station.contents()) {
                    tooltip.item(stack, stack.getHoverName());
                }
                if (!station.output().isEmpty()) {
                    tooltip.item(station.output(), station.output().getHoverName());
                }
                if (!station.making().isEmpty()) {
                    tooltip.item(station.making(), station.making().getHoverName());
                }
            }
        });
    }

    private static Component line(String name) {
        return Component.translatable("info." + ModInfo.ID + "." + name);
    }

    private static Component stars(String trait, int stars) {
        return Component.translatable("trait." + ModInfo.ID + "." + trait, "\u2605".repeat(stars) + "\u2606".repeat(5 - stars));
    }
}
