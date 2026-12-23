package com.itmecasey.heirloomorchards.dev;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;

/** The vanilla entity types the checks use, whose constants moved in Minecraft 26.2. */
final class Kinds {
    private Kinds() {
    }

    static final EntityType<ItemEntity> ITEM = EntityType.ITEM;
    static final EntityType<Boat> OAK_BOAT = EntityType.OAK_BOAT;
    static final EntityType<ChestBoat> OAK_CHEST_BOAT = EntityType.OAK_CHEST_BOAT;
    static final EntityType<WanderingTrader> WANDERING_TRADER = EntityType.WANDERING_TRADER;
}
