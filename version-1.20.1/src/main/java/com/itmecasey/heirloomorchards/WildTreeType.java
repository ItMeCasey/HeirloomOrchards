package com.itmecasey.heirloomorchards;

import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/** The feature type these versions configure with a {@link WildTreeFeature}. */
final class WildTreeType extends Feature<WildTreeFeature> {
    WildTreeType() {
        super(WildTreeFeature.CODEC.codec());
    }

    @Override
    public boolean place(FeaturePlaceContext<WildTreeFeature> context) {
        WildTreeFeature wild = context.config();
        return WildTrees.lucky(wild.ancient(), context.random()) && wild.plant(context.level(), context.random(), context.origin());
    }
}
