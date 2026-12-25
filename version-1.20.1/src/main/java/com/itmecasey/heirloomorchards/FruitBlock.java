package com.itmecasey.heirloomorchards;

import com.itmecasey.heirloomorchards.script.ScriptEvents;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.InteractionHand;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Fruit hanging under leaves, or the crown of the banana plant holding its bunch. It grows a size at a time from stage 0 to
 * {@link #RIPE}; right clicking ripe fruit picks it and the growing starts over.
 */
public final class FruitBlock extends Block implements Bonemeal, EntityBlock {
    public static final int RIPE = 3;
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, RIPE);
    public final Species species;
    public final Species.Fruit fruit;

    public FruitBlock(Species species, Species.Fruit fruit, Properties properties) {
        super(properties);
        this.species = species;
        this.fruit = fruit;
        registerDefaultState(defaultBlockState().setValue(STAGE, 0));
    }

    private boolean plant() {
        return species.shape == Species.Shape.BANANA;
    }

    @Override
    public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ModelShapes.outline(state);
    }

    /** Hanging fruit is walked through, as before; the banana plant's stalk is as solid as the stem under it. */
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return plant() ? ModelShapes.solid(state) : Shapes.empty();
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return plant() ? BananaStemBlock.standsOn(level.getBlockState(pos.below()))
                : level.getBlockState(pos.above()).getBlock() instanceof LeavesBlock;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos,
            BlockPos neighbourPos) {
        if (side == (plant() ? Direction.DOWN : Direction.UP) && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide() && !oldState.is(this) && state.getValue(STAGE) == 0 && !Growth.placing()) {
            start(level, pos, Settings.firstRipenDays.get());
        }
    }

    /** Time to grow one size: the days from picked to ripe, shared over the stages. */
    int stageTicks(double days, Level level, BlockPos pos) {
        return Math.max(1, Math.round(ripenTicks(days, level, pos) / (float) RIPE));
    }

    /** Ripening time here: the climate and speed of the tree, its rootstock size and its age. */
    int ripenTicks(double days, Level level, BlockPos pos) {
        double factor = 1;
        if (level.getBlockEntity(pos) instanceof TreeBlockEntity entity) {
            factor *= entity.size() == TreeBlockEntity.DWARF ? Settings.dwarfRipen.get()
                    : entity.size() == TreeBlockEntity.GIANT ? Settings.giantRipen.get() : 1;
            int age = entity.age(level);
            factor *= age < 0 ? Settings.youngRegrow.get() : age > 0 ? Settings.oldRegrow.get() : 1;
        }
        return Settings.ripenTicks(days * factor, species, TreeBlockEntity.traits(level, pos), level, pos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) < RIPE) {
            grow(level, pos, state);
            if (state.getValue(STAGE) + 1 < RIPE) {
                level.scheduleTick(pos, this, stageTicks(days(level, pos), level, pos));
            }
        }
    }

    /** The days the growing now under way takes: a first ripening, a regrowth or a graft. */
    private static double days(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TreeBlockEntity entity && entity.ripening() > 0 ? entity.ripening()
                : Settings.firstRipenDays.get();
    }

    private void grow(ServerLevel level, BlockPos pos, BlockState state) {
        int next = state.getValue(STAGE) + 1;
        level.setBlock(pos, state.setValue(STAGE, next), 3);
        if (next == RIPE) {
            Growth.blossom(level, pos.above(), false);
        }
    }

    /** Starts growing from the current stage, taking {@code days} from bare to ripe. */
    void start(Level level, BlockPos pos, double days) {
        if (level.getBlockEntity(pos) instanceof TreeBlockEntity entity) {
            entity.ripening(days);
        }
        level.scheduleTick(pos, this, stageTicks(days, level, pos));
    }

    /** Neither has an item of its own: picking the block gives the fruit, or the sapling a whole banana plant grows from. */
    @SuppressWarnings({"deprecation", "removal"}) // Forge and NeoForge mark it; Fabric has no other
    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(Content.item(plant() ? species.id() + "_sapling" : fruit.item()));
    }

    private InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(STAGE) < RIPE) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            pick(server, pos, state);
        }
        return InteractionResult.SUCCESS;
    }

    /** A grafting knife takes a cutting; a cutting from a related tree turns this spot into its fruit. */
    private InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        boolean knife = stack.is(Content.item("grafting_knife"));
        Graft graft = ItemData.graft(stack);
        if (plant() || !knife && graft == null) {
            return null;
        }
        if (level instanceof ServerLevel server) {
            if (knife) {
                popResource(server, pos, cutting(server, pos));
                server.playSound(null, pos, Sounds.TAKE_CUTTING.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            } else if (graft(server, pos, graft, ItemData.traits(stack))) {
                Clamp.consume(stack, 1, player);
                server.playSound(null, pos, Sounds.GRAFT_BRANCH.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            } else {
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.SUCCESS;
    }

    public ItemStack cutting(ServerLevel level, BlockPos pos) {
        return Graft.cutting(fruit, TreeBlockEntity.traits(level, pos));
    }

    /** Grafts a cutting here. False when the trees are not related or this one already carries its fill of fruit kinds. */
    public boolean graft(ServerLevel level, BlockPos pos, Graft graft, Traits traits) {
        if (!(Growth.block("hanging_" + graft.fruit()) instanceof FruitBlock other) || other == this
                || !other.species.family().equals(species.family()) || !(level.getBlockEntity(pos) instanceof TreeBlockEntity own)) {
            return false;
        }
        long tree = own.tree();
        int range = 8;
        Set<Block> kinds = new HashSet<>();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-range, -range, -range), pos.offset(range, range, range))) {
            if (level.getBlockState(at).getBlock() instanceof FruitBlock hanging
                    && level.getBlockEntity(at) instanceof TreeBlockEntity entity && entity.tree() == tree) {
                kinds.add(hanging);
            }
        }
        if (!kinds.contains(other) && kinds.size() >= Settings.graftMaxKinds.get()) {
            return false;
        }
        long born = own.born();
        int size = own.size();
        long pruned = own.prunedUntil();
        Growth.place(level, pos, other.defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof TreeBlockEntity entity) {
            entity.set(traits, tree);
            entity.grown(born, size);
            entity.prune(pruned);
        }
        other.start(level, pos, Settings.graftDays.get());
        Growth.blossom(level, pos.above(), true);
        return true;
    }

    /** Drops the ripe fruit and starts it growing back. */
    public void pick(ServerLevel level, BlockPos pos, BlockState state) {
        List<ItemStack> picked = harvest(level, pos);
        ScriptEvents.fire("pick", "x", pos.getX(), "y", pos.getY(), "z", pos.getZ(), "tree", species.id(), "fruit", fruit.item(),
                "count", picked.get(0).getCount());
        picked.forEach(stack -> popResource(level, pos, stack));
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.getRandom().nextFloat() * 0.4F);
        level.setBlock(pos, state.setValue(STAGE, 0), 3);
        start(level, pos, Settings.regrowDays.get());
        Growth.blossom(level, pos.above(), true);
    }

    /**
     * What one picking gives: the fruit, more of it now and then from a tree in its prime, pruned, pollinated or near bees, and
     * now and then a seeded sapling. With a partner tree near, the seed crosses the two; alone, it is a copy of its parent.
     */
    public List<ItemStack> harvest(ServerLevel level, BlockPos pos) {
        Traits traits = TreeBlockEntity.traits(level, pos);
        Traits partner = partner(level, pos);
        RandomSource random = level.getRandom();
        int count = Settings.fruitPerPick.get();
        int flavor = traits.flavor();
        if (level.getBlockEntity(pos) instanceof TreeBlockEntity entity) {
            int age = entity.age(level);
            if (age == 0 && random.nextDouble() < Settings.primeBonusChance.get()) {
                count++;
            }
            if (age > 0) {
                flavor = Math.min(5, flavor + Settings.oldFlavorStars.get());
            }
            if (entity.prunedUntil() > level.getGameTime() && random.nextDouble() < Settings.pruneBonusChance.get()) {
                count++;
            }
        }
        if (partner != null && random.nextDouble() < Settings.pollinationBonusChance.get()) {
            count++;
        }
        if (random.nextDouble() < Settings.beeBonusChance.get() && beesNear(level, pos)) {
            count++;
        }
        List<ItemStack> picked = new ArrayList<>();
        Traits tasted = new Traits(traits.yield(), traits.speed(), flavor, traits.hardiness(), traits.variety());
        picked.add(tasted.fruit(new ItemStack(Content.item(fruit.item()), count)));
        if (random.nextDouble() < Settings.seedChance.get()) {
            Traits seed = partner == null ? traits : traits.cross(partner, random);
            int variety = java.util.Arrays.asList(species.fruits).indexOf(fruit);
            seed = new Traits(seed.yield(), seed.speed(), seed.flavor(), seed.hardiness(), species.fruits.length > 1 ? variety : -1);
            picked.add(seed.sapling(new ItemStack(Content.item(species.id() + "_sapling"))));
        }
        return picked;
    }

    private static boolean beesNear(ServerLevel level, BlockPos pos) {
        int range = Settings.beeRange.get();
        return BlockPos.betweenClosedStream(pos.offset(-range, -range, -range), pos.offset(range, range, range))
                .anyMatch(at -> level.getBlockState(at).is(net.minecraft.tags.BlockTags.BEEHIVES));
    }

    /** The traits of the nearest fruit of a related tree other than this one, or null. */
    private Traits partner(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof TreeBlockEntity own)) {
            return null;
        }
        int range = Settings.pollinationRange.get();
        Traits found = null;
        double nearest = Double.MAX_VALUE;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-range, -range, -range), pos.offset(range, range, range))) {
            if (level.getBlockState(at).getBlock() instanceof FruitBlock other && other.species.family().equals(species.family())
                    && level.getBlockEntity(at) instanceof TreeBlockEntity entity && entity.tree() != own.tree() && at.distSqr(pos) < nearest) {
                nearest = at.distSqr(pos);
                found = entity.traits();
            }
        }
        return found;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TreeBlockEntity(pos, state);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof TreeBlockEntity entity) {
            drops.forEach(stack -> {
                if (stack.is(Content.item(species.id() + "_sapling"))) {
                    entity.traits().sapling(stack);
                } else {
                    entity.traits().fruit(stack);
                }
            });
        }
        return drops;
    }

    @Override
    public boolean canBonemeal(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(STAGE) < RIPE;
    }

    @Override
    public boolean bonemealWorks(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void bonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        grow(level, pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        InteractionResult result = useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit);
        if (result != null) {
            return result;
        }
        return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
    }
}
