package com.itmecasey.heirloomorchards;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** A chest boat of one of this mod's woods. */
public class OrchardChestBoat extends ChestBoat {
    public final String set;

    public OrchardChestBoat(EntityType<? extends Boat> type, Level level, String set) {
        super(type, level);
        this.set = set;
    }

    /** A boat broken by a fall drops planks, which the game only knows its own woods for. */
    @Override
    public net.minecraft.world.entity.item.ItemEntity spawnAtLocation(net.minecraft.world.level.ItemLike item) {
        return super.spawnAtLocation(item.asItem() == net.minecraft.world.item.Items.OAK_PLANKS ? Content.item(set + "_planks") : item);
    }

    @Override
    public Item getDropItem() {
        return Content.item(set + "_chest_boat");
    }
}
