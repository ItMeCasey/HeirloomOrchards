package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import com.itmecasey.heirloomorchards.ModInfo;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The block entities of saplings and fruit, the stations and the taps, and the item components that carry stars. */
public final class OrchardContent {
    public static Supplier<BlockEntityType<TreeBlockEntity>> TREE;
    public static Supplier<BlockEntityType<StationBlockEntity>> STATION;
    public static Supplier<BlockEntityType<SapTapBlockEntity>> SAP_TAP;
    public static Supplier<DataComponentType<Traits>> TRAITS;
    public static Supplier<DataComponentType<Integer>> FLAVOR;
    public static Supplier<DataComponentType<Graft>> GRAFT;

    private OrchardContent() {
    }

    static void register() {
        TRAITS = BarelyCoreRegistrations.register(ModInfo.ID, Registries.DATA_COMPONENT_TYPE, "traits",
                name -> DataComponentType.<Traits>builder().persistent(Traits.CODEC).networkSynchronized(Traits.STREAM_CODEC).build());
        FLAVOR = BarelyCoreRegistrations.register(ModInfo.ID, Registries.DATA_COMPONENT_TYPE, "flavor",
                name -> DataComponentType.<Integer>builder().persistent(Codec.intRange(1, 5)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        GRAFT = BarelyCoreRegistrations.register(ModInfo.ID, Registries.DATA_COMPONENT_TYPE, "graft",
                name -> DataComponentType.<Graft>builder().persistent(Graft.CODEC).networkSynchronized(Graft.STREAM_CODEC).build());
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
        BarelyCoreRegistrations.register(ModInfo.ID, Registries.FEATURE_TYPE, "wild_tree", name -> WildTreeFeature.CODEC);
        BarelyCoreRegistrations.register(ModInfo.ID, Registries.CONTEXT_INT_PROVIDER_TYPE, "config", name -> TraderNumber.CODEC);
    }
}
