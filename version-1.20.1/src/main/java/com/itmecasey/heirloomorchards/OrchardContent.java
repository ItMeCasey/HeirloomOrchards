package com.itmecasey.heirloomorchards;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The block entities of saplings and fruit, the stations and the taps. Stars live in item tags on this version. */
public final class OrchardContent {
    public static Supplier<BlockEntityType<TreeBlockEntity>> TREE;
    public static Supplier<BlockEntityType<StationBlockEntity>> STATION;
    public static Supplier<BlockEntityType<SapTapBlockEntity>> SAP_TAP;

    private OrchardContent() {
    }

    static void register() {
        TREE = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK_ENTITY_TYPE, "tree",
                name -> BarelyCoreRegistrations.blockEntityType(TreeBlockEntity::new, Content.BLOCKS.stream().map(Supplier::get)
                        .filter(b -> b instanceof OrchardSaplingBlock || b instanceof FruitBlock).toArray(Block[]::new)));
        STATION = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK_ENTITY_TYPE, "station",
                name -> BarelyCoreRegistrations.blockEntityType(StationBlockEntity::new, Content.BLOCKS.stream().map(Supplier::get)
                        .filter(b -> b instanceof StationBlock).toArray(Block[]::new)));
        SAP_TAP = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK_ENTITY_TYPE, "sap_tap",
                name -> BarelyCoreRegistrations.blockEntityType(SapTapBlockEntity::new, Content.BLOCKS.stream().map(Supplier::get)
                        .filter(b -> b instanceof SapTapBlock).toArray(Block[]::new)));
        // hoppers and pipes: the block entities say what each side takes and gives
        BarelyCoreStorages.exposeItems(STATION, (station, side) -> station);
        BarelyCoreStorages.exposeItems(SAP_TAP, (tap, side) -> tap);
        Game.registerWorldgen();
    }
}
