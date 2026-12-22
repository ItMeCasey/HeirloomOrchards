package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.heirloomorchards.ModInfo;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * A wild orchard tree, or with {@code ancient} a rare giant one with better traits. The datapack's feature lists which kinds
 * grow in a place; of those, only the ones that like its climate and whose sapling could be planted there do. How often it is tried is in the config.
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
        if (!Settings.wildTrees.get() || random.nextInt(ancient ? Settings.ancientRarity.get() : Settings.wildRarity.get()) != 0) {
            return false;
        }
        return plant(level, random, origin);
    }

    /** Whether the tree's sapling takes this ground, so a wild tree can always be replanted where it stood. */
    private static boolean plantable(Species kind, WorldGenLevel level, BlockPos origin) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(ModInfo.ID, kind.id() + "_sapling"))
                .defaultBlockState().canSurvive(level, origin);
    }

    /** Grows one tree here without the rarity roll. */
    public boolean plant(WorldGenLevel level, RandomSource random, BlockPos origin) {
        if (!level.getBlockState(origin.below()).is(BlockTags.SUPPORTS_VEGETATION) && !level.getBlockState(origin.below()).is(BlockTags.SAND)
                || !level.getFluidState(origin).isEmpty()) {
            return false;
        }
        List<Species> suited = new ArrayList<>();
        for (String name : species) {
            for (Species kind : Species.values()) {
                if (kind.id().equals(name) && Settings.likesClimate(kind, level, origin) && plantable(kind, level, origin)) {
                    suited.add(kind);
                }
            }
        }
        if (suited.isEmpty()) {
            return false;
        }
        Species kind = suited.get(random.nextInt(suited.size()));
        double days = ancient ? Settings.oldDays.get() + 1 : Settings.wildAgeDays.get();
        long born = level.getLevel().getGameTime() - (long) (days * 24000);
        Traits traits = Traits.WILD;
        if (ancient) {
            int low = Settings.ancientStars.get();
            traits = new Traits(low + random.nextInt(6 - low), low + random.nextInt(6 - low), low + random.nextInt(6 - low),
                    low + random.nextInt(6 - low), -1);
        }
        int size = ancient && kind != Species.BANANA ? TreeBlockEntity.GIANT : TreeBlockEntity.STANDARD;
        return Growth.grow(kind, level, origin, random, new Growth.Start(traits, size, born, true, ancient));
    }
}
