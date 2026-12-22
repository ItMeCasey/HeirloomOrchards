package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.heirloomorchards.neoforge.script.ScriptEvents;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What a press or a rack holds. The press keeps one kind of fruit until a container is brought, then runs one batch. The rack
 * holds single pieces, each drying on its own clock. Ingredient stars carry over to what comes out.
 */
public final class StationBlockEntity extends BlockEntity {
    /** A stack on the station: when it is ready (game time, 0 for not running) and what it turns into (empty for nothing yet). */
    private record Held(ItemStack item, long ready, ItemStack result) {
        static final Codec<Held> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStack.CODEC.fieldOf("item").forGetter(Held::item),
                Codec.LONG.fieldOf("ready").forGetter(Held::ready),
                ItemStack.OPTIONAL_CODEC.fieldOf("result").forGetter(Held::result)).apply(i, Held::new));
    }

    private final List<Held> held = new ArrayList<>();
    /** The press's running batch. */
    private ItemStack making = ItemStack.EMPTY;
    /** What went into the running batch, given back if the press is broken before it is done. */
    private final List<ItemStack> used = new ArrayList<>();
    private long done;

    public StationBlockEntity(BlockPos pos, BlockState state) {
        super(OrchardContent.STATION.get(), pos, state);
    }

    private boolean press() {
        return ((StationBlock) getBlockState().getBlock()).press();
    }

    /** What the station holds, for tooltips, scripts and tests. */
    public List<ItemStack> contents() {
        return held.stream().map(h -> h.item().copy()).toList();
    }

    public ItemStack making() {
        return making.copy();
    }

    /** Ticks until the next thing is ready, or -1 when nothing is running. */
    public long remaining() {
        long next = -1;
        long now = level.getGameTime();
        if (!making.isEmpty()) {
            next = Math.max(0, done - now);
        }
        for (Held h : held) {
            if (h.ready() > now && (next < 0 || h.ready() - now < next)) {
                next = h.ready() - now;
            }
        }
        return next;
    }

    /** Puts the held item in, as a player's right click does. False when the station cannot take it. */
    public boolean put(ServerLevel level, Player player, ItemStack stack) {
        return press() ? putPress(level, player, stack) : putRack(level, player, stack);
    }

    private boolean putPress(ServerLevel level, Player player, ItemStack stack) {
        if (!making.isEmpty()) {
            return false;
        }
        List<ProcessRecipe> recipes = Processes.of(level, true);
        ItemStack in = held.isEmpty() ? ItemStack.EMPTY : held.getFirst().item();
        // a container for what is already loaded starts the batch
        if (!in.isEmpty()) {
            for (ProcessRecipe recipe : recipes) {
                if (recipe.ingredient().test(in) && in.getCount() >= recipe.count()
                        && recipe.container().map(c -> c.test(stack)).orElse(false)) {
                    ItemStack result = graded(recipe.result().create(), List.of(in));
                    List<ItemStack> batch = List.of(in.copyWithCount(recipe.count()), stack.copyWithCount(1));
                    stack.consume(1, player);
                    in.shrink(recipe.count());
                    if (in.isEmpty()) {
                        held.clear();
                    }
                    start(level, recipe, result, batch);
                    return true;
                }
            }
        }
        if (!in.isEmpty() && !ItemStack.isSameItemSameComponents(in, stack)) {
            return false;
        }
        int room = recipes.stream().filter(r -> r.ingredient().test(stack)).mapToInt(ProcessRecipe::count).max().orElse(0) - in.getCount();
        int moved = Math.min(room, stack.getCount());
        if (moved <= 0) {
            return false;
        }
        ItemStack now = stack.copyWithCount(in.getCount() + moved);
        stack.consume(moved, player);
        held.clear();
        held.add(new Held(now, 0, ItemStack.EMPTY));
        sound(level, SoundEvents.WOOD_PLACE);
        update(level);
        // a recipe that needs no container starts as soon as it is full
        recipes.stream().filter(r -> r.container().isEmpty() && r.ingredient().test(now) && now.getCount() >= r.count()).findFirst()
                .ifPresent(r -> {
                    ItemStack result = graded(r.result().create(), List.of(now));
                    List<ItemStack> batch = List.of(now.copyWithCount(r.count()));
                    now.shrink(r.count());
                    if (now.isEmpty()) {
                        held.clear();
                    }
                    start(level, r, result, batch);
                });
        return true;
    }

    private void start(ServerLevel level, ProcessRecipe recipe, ItemStack result, List<ItemStack> batch) {
        int ticks = recipe.time() > 0 ? recipe.time() : Math.max(1, (int) Math.round(Settings.pressSeconds.get() * 20));
        making = result;
        used.clear();
        used.addAll(batch);
        done = level.getGameTime() + ticks;
        level.scheduleTick(worldPosition, getBlockState().getBlock(), ticks);
        sound(level, SoundEvents.PISTON_EXTEND);
        Visuals.pressing(level, worldPosition, recipe.ingredient().items().findFirst().map(h -> new ItemStack(h.value())).orElse(result));
        update(level);
    }

    private boolean putRack(ServerLevel level, Player player, ItemStack stack) {
        var recipe = Processes.drying(level, stack);
        if (recipe.isEmpty() || held.size() >= Settings.rackSlots.get()) {
            return false;
        }
        ProcessRecipe r = recipe.get();
        ItemStack piece = stack.copyWithCount(r.count());
        if (stack.getCount() < r.count()) {
            return false;
        }
        int ticks = r.time() > 0 ? r.time() : Math.max(1, (int) Math.round(Settings.dryMinutes.get() * 1200));
        stack.consume(r.count(), player);
        held.add(new Held(piece, level.getGameTime() + ticks, graded(r.result().create(), List.of(piece))));
        sound(level, SoundEvents.WOOD_PLACE);
        level.scheduleTick(worldPosition, getBlockState().getBlock(), (int) remaining());
        update(level);
        return true;
    }

    /** Takes out what an empty hand can: dried pieces first, else what has not been used yet. */
    public boolean take(ServerLevel level, Player player) {
        if (held.isEmpty()) {
            return false;
        }
        long now = level.getGameTime();
        List<Held> ready = held.stream().filter(h -> !h.result().isEmpty() && h.ready() <= now).toList();
        List<ItemStack> out = new ArrayList<>();
        if (!ready.isEmpty()) {
            ready.forEach(h -> out.add(h.result().copy()));
            held.removeAll(ready);
        } else {
            out.add(held.removeLast().item().copy());
        }
        for (ItemStack stack : out) {
            if (player == null || !player.getInventory().add(stack)) {
                Block.popResource(level, worldPosition.above(), stack);
            }
        }
        sound(level, SoundEvents.ITEM_PICKUP);
        update(level);
        return true;
    }

    void tick(ServerLevel level) {
        long now = level.getGameTime();
        if (!making.isEmpty() && done <= now) {
            ScriptEvents.fire("press", "x", worldPosition.getX(), "y", worldPosition.getY(), "z", worldPosition.getZ(), "result",
                    BuiltInRegistries.ITEM.getKey(making.getItem()).toString(), "count", making.getCount());
            Block.popResource(level, worldPosition.above(), making);
            making = ItemStack.EMPTY;
            used.clear();
            sound(level, SoundEvents.BOTTLE_FILL);
        }
        if (!press() && held.stream().anyMatch(h -> h.ready() <= now)) {
            Visuals.dried(level, worldPosition);
            ScriptEvents.fire("dry", "x", worldPosition.getX(), "y", worldPosition.getY(), "z", worldPosition.getZ());
        }
        long left = remaining();
        if (left > 0) {
            level.scheduleTick(worldPosition, getBlockState().getBlock(), (int) Math.min(left, Integer.MAX_VALUE));
        }
        update(level);
    }

    private void update(ServerLevel level) {
        setChanged();
        int stage;
        if (press()) {
            stage = !making.isEmpty() ? 2 : held.isEmpty() ? 0 : 1;
        } else {
            long now = level.getGameTime();
            stage = held.isEmpty() ? 0 : held.stream().anyMatch(h -> h.ready() > now) ? 1 : 2;
        }
        BlockState state = level.getBlockState(worldPosition);
        if (state.getBlock() instanceof StationBlock && state.getValue(StationBlock.STAGE) != stage) {
            level.setBlock(worldPosition, state.setValue(StationBlock.STAGE, stage), 3);
        }
    }

    private void sound(ServerLevel level, SoundEvent sound) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    /** Gives the result the average flavor stars of what went in. */
    static ItemStack graded(ItemStack result, List<ItemStack> from) {
        int count = 0;
        int stars = 0;
        for (ItemStack stack : from) {
            count += stack.getCount();
            stars += stack.getOrDefault(OrchardContent.FLAVOR.get(), 1) * stack.getCount();
        }
        int flavor = count == 0 ? 1 : (int) Math.round(stars / (double) count);
        if (flavor > 1) {
            result.set(OrchardContent.FLAVOR.get(), flavor);
            result.set(DataComponents.LORE, new ItemLore(List.of(Traits.line("flavor", flavor))));
        }
        return result;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        long now = level.getGameTime();
        for (Held h : held) {
            Block.popResource(level, pos, !h.result().isEmpty() && h.ready() <= now ? h.result().copy() : h.item().copy());
        }
        // a finished batch comes out; one under way gives back what went into it
        if (!making.isEmpty()) {
            if (done <= now) {
                Block.popResource(level, pos, making.copy());
            } else {
                used.forEach(stack -> Block.popResource(level, pos, stack.copy()));
            }
        }
        held.clear();
        used.clear();
        making = ItemStack.EMPTY;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        held.clear();
        input.read("held", Held.CODEC.listOf()).ifPresent(held::addAll);
        making = input.read("making", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        used.clear();
        input.read("used", ItemStack.CODEC.listOf()).ifPresent(used::addAll);
        done = input.getLongOr("done", 0L);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("held", Held.CODEC.listOf(), List.copyOf(held));
        output.store("making", ItemStack.OPTIONAL_CODEC, making);
        output.store("used", ItemStack.CODEC.listOf(), List.copyOf(used));
        output.putLong("done", done);
    }
}
