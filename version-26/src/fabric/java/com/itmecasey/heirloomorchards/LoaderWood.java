package com.itmecasey.heirloomorchards;

import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/** Adds a wood type to the game's list, which each loader opens up differently. */
final class LoaderWood {
    private LoaderWood() {
    }

    static WoodType register(String name, BlockSetType set) {
        return new WoodTypeBuilder().register(Identifier.parse(name), set);
    }
}
