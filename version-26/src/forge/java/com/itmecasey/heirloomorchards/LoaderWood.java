package com.itmecasey.heirloomorchards;

import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/** Adds a wood type to the game's list, which each loader opens up differently. */
final class LoaderWood {
    private LoaderWood() {
    }

    static WoodType register(String name, BlockSetType set) {
        return WoodType.register(new WoodType(name, set));
    }
}
