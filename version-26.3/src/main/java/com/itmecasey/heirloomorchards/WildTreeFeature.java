package com.itmecasey.heirloomorchards;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * A wild orchard tree, or with {@code ancient} a rare giant one with better traits. The datapack's feature lists which kinds
 * grow in a place; of those, only the ones that like its climate and whose sapling could be planted there do.
 */
public record WildTreeFeature(List<String> species, boolean ancient) implements Feature {
    public static final MapCodec<WildTreeFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.listOf().fieldOf("species").forGetter(WildTreeFeature::species),
            Codec.BOOL.optionalFieldOf("ancient", false).forGetter(WildTreeFeature::ancient)).apply(i, WildTreeFeature::new));

    @Override
    public MapCodec<WildTreeFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        return WildTrees.lucky(ancient, random) && plant(level, random, origin);
    }

    /** Grows one tree here without the rarity roll. */
    public boolean plant(WorldGenLevel level, RandomSource random, BlockPos origin) {
        return WildTrees.plant(species, ancient, level, random, origin);
    }
}
