package com.itmecasey.heirloomorchards;

// core-bypass: Core has no wood type registration, and Fabric keeps the game's method private
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/** Adds a wood type to the game's list, which each loader opens up differently. */
final class LoaderWood {
    private LoaderWood() {
    }

    static WoodType register(String name, BlockSetType set) {
        // core-bypass: see the import
        return new WoodTypeBuilder().register(ResourceLocation.parse(name), set);
    }
}
