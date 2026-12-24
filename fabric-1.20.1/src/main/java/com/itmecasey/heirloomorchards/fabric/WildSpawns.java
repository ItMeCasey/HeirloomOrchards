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
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:ancient_beach"), List.of("#minecraft:is_beach"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:ancient_desert"), List.of("#c:desert"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:ancient_temperate"), List.of("#minecraft:is_forest"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:ancient_temperate"), List.of("#c:plains"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:ancient_tropical"), List.of("#minecraft:is_jungle"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:ancient_warm"), List.of("#minecraft:is_savanna"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:ancient_warm"), List.of("#minecraft:is_badlands"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:wild_beach"), List.of("#minecraft:is_beach"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:wild_desert"), List.of("#c:desert"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:wild_temperate"), List.of("#minecraft:is_forest"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:wild_temperate"), List.of("#c:plains"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:wild_tropical"), List.of("#minecraft:is_jungle"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:wild_warm"), List.of("#minecraft:is_savanna"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
        BarelyCoreFlora.addBiomeFeature(new ResourceLocation("heirloomorchards:wild_warm"), List.of("#minecraft:is_badlands"),
                GenerationStep.Decoration.VEGETAL_DECORATION);
    }
}
