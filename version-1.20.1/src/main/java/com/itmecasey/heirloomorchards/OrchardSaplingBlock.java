package com.itmecasey.heirloomorchards;

import com.itmecasey.heirloomorchards.ModInfo;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Blocks;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A sapling that grows like a vanilla one: in light, on random ticks, hurried by bone meal. The long wait is the fruit's. */
public final class OrchardSaplingBlock extends SaplingBase implements Bonemeal, EntityBlock {
    public static final IntegerProperty STAGE = BlockStateProperties.STAGE;
    /** The warm-climate trees that grow wild in savannas and badlands. */
    private static final TagKey<Block> RED_SAND_SAPLINGS = TagKey.create(Registries.BLOCK,
            com.itmecasey.heirloomorchards.Ids.of(ModInfo.ID, "red_sand_saplings"));
    public final Species species;

    public OrchardSaplingBlock(Species species, Properties properties) {
        super(properties);
        this.species = species;
        registerDefaultState(defaultBlockState().setValue(STAGE, 0));
    }

    /** Palms grow wild on beaches and in deserts, so their saplings take sand too, and badlands trees take red sand. */
    @Override
    public boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return super.mayPlaceOn(state, level, pos) || species.shape == Species.Shape.PALM && state.is(BlockTags.SAND)
                || state.is(Blocks.RED_SAND) && defaultBlockState().is(RED_SAND_SAPLINGS);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ModelShapes.outline(state);
    }

    @Override
    public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (loaded(level, pos) && level.getMaxLocalRawBrightness(pos.above()) >= 9
                && random.nextDouble() * Settings.saplingChance.get() * Settings.speedFactor(TreeBlockEntity.traits(level, pos)) < 1) {
            advance(level, pos, state, random);
        }
    }

    /** One step, as vanilla saplings take two to become a tree. A tree with no room stays a sapling and tries again. */
    private void advance(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (state.getValue(STAGE) == 0) {
            level.setBlock(pos, state.setValue(STAGE, 1), 260);
        } else if (Growth.grow(species, level, pos, random)) {
            com.itmecasey.heirloomorchards.script.ScriptEvents.fire("grow", "x", pos.getX(), "y", pos.getY(), "z", pos.getZ(),
                    "tree", species.id());
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TreeBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof TreeBlockEntity entity) {
            entity.set(ItemData.traits(stack), pos.asLong());
        }
    }

    /** A rootstock makes the tree this sapling becomes dwarf or giant. A banana plant takes none. */
    private InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        int size = stack.is(Content.item("dwarf_rootstock")) ? TreeBlockEntity.DWARF
                : stack.is(Content.item("giant_rootstock")) ? TreeBlockEntity.GIANT : TreeBlockEntity.STANDARD;
        if (size == TreeBlockEntity.STANDARD || species == Species.BANANA) {
            return null;
        }
        if (level.getBlockEntity(pos) instanceof TreeBlockEntity entity) {
            if (entity.size() != TreeBlockEntity.STANDARD) {
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide()) {
                entity.grown(TreeBlockEntity.UNKNOWN, size);
                Clamp.consume(stack, 1, player);
                level.playSound(null, pos, Game.axeStrip(), SoundSource.BLOCKS, 0.8F, 1.1F);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof TreeBlockEntity entity) {
            drops.forEach(entity.traits()::sapling);
            if (entity.size() != TreeBlockEntity.STANDARD) {
                drops.add(new ItemStack(Content.item(entity.size() == TreeBlockEntity.DWARF ? "dwarf_rootstock" : "giant_rootstock")));
            }
        }
        return drops;
    }

    @Override
    public boolean canBonemeal(LevelReader level, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean bonemealWorks(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return random.nextFloat() < 0.45F;
    }

    @Override
    public void bonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        advance(level, pos, state, random);
    }

    /** A sapling like this one with other properties, for the versions whose blocks have a codec. */
    OrchardSaplingBlock copy(BlockBehaviour.Properties properties) {
        return new OrchardSaplingBlock(species, properties);
    }

    /** The chunks beside the sapling, which the light it reads comes from. */
    private static boolean loaded(ServerLevel level, BlockPos pos) {
        for (int x = pos.getX() - 1 >> 4; x <= pos.getX() + 1 >> 4; x++) {
            for (int z = pos.getZ() - 1 >> 4; z <= pos.getZ() + 1 >> 4; z++) {
                if (!level.getChunkSource().hasChunk(x, z)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        InteractionResult result = useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit);
        if (result != null) {
            return result;
        }
        return InteractionResult.PASS;
    }
}
