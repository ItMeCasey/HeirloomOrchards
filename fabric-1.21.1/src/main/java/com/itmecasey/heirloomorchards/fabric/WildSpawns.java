package com.itmecasey.heirloomorchards.fabric;

import com.itmecasey.barelycore.api.flora.BarelyCoreFlora;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.GenerationStep;

/** Written by scripts/port_data.py from the NeoForge biome modifier files. */
final class WildSpawns {
    private WildSpawns() {
    }

    static void add() {
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:ancient_beach"), List.of("#minecraft:is_beach"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:ancient_desert"), List.of("#c:is_desert"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:ancient_temperate"), List.of("#minecraft:is_forest"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:ancient_temperate"), List.of("#c:is_plains"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:ancient_tropical"), List.of("#minecraft:is_jungle"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:ancient_warm"), List.of("#minecraft:is_savanna"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:ancient_warm"), List.of("#minecraft:is_badlands"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:wild_beach"), List.of("#minecraft:is_beach"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:wild_desert"), List.of("#c:is_desert"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:wild_temperate"), List.of("#minecraft:is_forest"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:wild_temperate"), List.of("#c:is_plains"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:wild_tropical"), List.of("#minecraft:is_jungle"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:wild_warm"), List.of("#minecraft:is_savanna"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(ResourceLocation.parse("heirloomorchards:wild_warm"), List.of("#minecraft:is_badlands"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
    }
}
