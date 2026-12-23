package com.itmecasey.heirloomorchards;

import com.itmecasey.heirloomorchards.ModInfo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;

/** Growing a wild orchard tree; each version's feature class only reads its own datapack format. */
final class WildTrees {
    private WildTrees() {
    }

    /** The rarity roll the world generator makes before it plants one. */
    static boolean lucky(boolean ancient, RandomSource random) {
        return Settings.wildTrees.get() && random.nextInt(ancient ? Settings.ancientRarity.get() : Settings.wildRarity.get()) == 0;
    }

    /** Whether the tree's sapling takes this ground, so a wild tree can always be replanted where it stood. */
    private static boolean plantable(Species kind, WorldGenLevel level, BlockPos origin) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(ModInfo.ID, kind.id() + "_sapling"))
                .defaultBlockState().canSurvive(level, origin);
    }

    /** Grows one tree here without the rarity roll. */
    static boolean plant(List<String> species, boolean ancient, WorldGenLevel level, RandomSource random, BlockPos origin) {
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
