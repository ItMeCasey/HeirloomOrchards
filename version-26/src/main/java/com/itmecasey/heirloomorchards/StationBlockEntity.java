package com.itmecasey.heirloomorchards;

import com.itmecasey.heirloomorchards.script.ScriptEvents;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What a press or a rack holds. The press keeps one kind of fruit until a container is brought, then runs one batch and keeps
 * what comes out until it is taken. The rack holds single pieces, each drying on its own clock. Ingredient stars carry over to
 * what comes out.
 *
 * <p>Hoppers and pipes put things in from the top and sides and take what is made from the bottom. The press's slots are
 * fruit, container and output; the rack has one slot for each piece.
 */
public final class StationBlockEntity extends SyncedBlockEntity implements WorldlyContainer {
    private static final int FRUIT = 0;
    private static final int BOTTLE = 1;
    private static final int OUTPUT = 2;
    private static final int[] PRESS_IN = {FRUIT, BOTTLE};
    private static final int[] PRESS_OUT = {OUTPUT};

    /** A stack on the station: when it is ready (game time, 0 for not running) and what it turns into (empty for nothing yet). */
    private record Held(ItemStack item, long ready, ItemStack result) {
        static final Held NONE = new Held(ItemStack.EMPTY, 0, ItemStack.EMPTY);

        /** Nothing left: never filled, or its dried piece has been taken. */
        boolean free() {
            return item.isEmpty() || ready > 0 && result.isEmpty();
        }

        static final Codec<Held> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStack.OPTIONAL_CODEC.fieldOf("item").forGetter(Held::item),
                Codec.LONG.fieldOf("ready").forGetter(Held::ready),
                ItemStack.OPTIONAL_CODEC.fieldOf("result").forGetter(Held::result)).apply(i, Held::new));
    }

    /** The press's fruit, or the rack's pieces. A rack slot keeps its place, so hoppers and pipes can count on it. */
    private final List<Held> held = new ArrayList<>();
    /** Containers a hopper or pipe has left for the press. */
    private ItemStack bottles = ItemStack.EMPTY;
    /** What the press has made and nobody has taken yet. */
    private ItemStack output = ItemStack.EMPTY;
    /** Set when the contents may have changed from outside, for the next tick to act on. */
    private boolean dirty = true;
    /** The press's running batch. */
    private ItemStack making = ItemStack.EMPTY;
    /** What went into the running batch, given back if the press is broken before it is done. */
    private final List<ItemStack> used = new ArrayList<>();
    private long done;
    /** How long the running batch takes in all, so how far it is can be drawn. */
    private int ticks;

    public StationBlockEntity(BlockPos pos, BlockState state) {
        super(OrchardContent.STATION.get(), pos, state);
    }

    private boolean press() {
        return ((StationBlock) getBlockState().getBlock()).press();
    }

    /** What the station holds, for tooltips, scripts and tests. */
    public List<ItemStack> contents() {
        return held.stream().filter(h -> !h.free()).map(h -> h.item().copy()).toList();
    }

    /** What the press has finished and still holds. */
    public ItemStack output() {
        return output.copy();
    }

    public ItemStack making() {
        return making.copy();
    }

    /** What went into the running batch: the fruit, then the container if there is one. Empty when nothing is pressing. */
    List<ItemStack> batch() {
        return making.isEmpty() ? List.of() : used;
    }

    /** How far the running batch is, from 0 to 1. */
    float progress(float partialTicks) {
        return level == null || ticks <= 0 ? 1.0F : Math.clamp(1.0F - (done - level.getGameTime() - partialTicks) / ticks, 0.0F, 1.0F);
    }

    /** Ticks until the next thing is ready, or -1 when nothing is running. */
    public long remaining() {
        long next = -1;
        long now = level.getGameTime();
        if (!making.isEmpty() && (done > now || fits(making))) {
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
        ItemStack in = fruit();
        // a container for what is already loaded starts the batch
        if (!in.isEmpty()) {
            for (ProcessRecipe recipe : recipes) {
                if (recipe.ingredient().test(in) && in.getCount() >= recipe.count()
                        && recipe.container().map(c -> c.test(stack)).orElse(false)) {
                    ItemStack result = graded(recipe.result().create(), List.of(in));
                    List<ItemStack> batch = List.of(in.copyWithCount(recipe.count()), stack.copyWithCount(1));
                    stack.consume(1, player);
                    spend(in, recipe.count());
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
        sound(level, Game.woodPlace());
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

    @SuppressWarnings({"deprecation", "removal"}) // no other call lists an ingredient's items
    private void start(ServerLevel level, ProcessRecipe recipe, ItemStack result, List<ItemStack> batch) {
        int ticks = recipe.time() > 0 ? recipe.time() : Math.max(1, (int) Math.round(Settings.pressSeconds.get() * 20));
        making = result;
        this.ticks = ticks;
        used.clear();
        used.addAll(batch);
        done = level.getGameTime() + ticks;
        level.scheduleTick(worldPosition, getBlockState().getBlock(), ticks);
        sound(level, Sounds.PRESS_WORKING.get());
        Visuals.pressing(level, worldPosition, recipe.ingredient().items().findFirst().map(h -> new ItemStack(h.value())).orElse(result));
        update(level);
    }

    private boolean putRack(ServerLevel level, Player player, ItemStack stack) {
        var recipe = Processes.drying(level, stack);
        int slot = freeSlot();
        if (recipe.isEmpty() || slot < 0) {
            return false;
        }
        ProcessRecipe r = recipe.get();
        ItemStack piece = stack.copyWithCount(r.count());
        if (stack.getCount() < r.count()) {
            return false;
        }
        stack.consume(r.count(), player);
        set(slot, drying(level, r, piece));
        sound(level, Game.woodPlace());
        schedule(level);
        update(level);
        return true;
    }

    private static Held drying(ServerLevel level, ProcessRecipe r, ItemStack piece) {
        int ticks = r.time() > 0 ? r.time() : Math.max(1, (int) Math.round(Settings.dryMinutes.get() * 1200));
        return new Held(piece, level.getGameTime() + ticks, graded(r.result().create(), List.of(piece)));
    }

    private int freeSlot() {
        for (int i = 0; i < Settings.rackSlots.get(); i++) {
            if (i >= held.size() || held.get(i).free()) {
                return i;
            }
        }
        return -1;
    }

    private void set(int slot, Held piece) {
        while (held.size() <= slot) {
            held.add(Held.NONE);
        }
        held.set(slot, piece);
    }

    /** One scheduled tick is pending for a block at most, so this asks for the soonest. */
    private void schedule(ServerLevel level) {
        long left = remaining();
        if (left >= 0) {
            level.scheduleTick(worldPosition, getBlockState().getBlock(), (int) Math.clamp(left, 1, Integer.MAX_VALUE));
        }
    }

    /** Takes out what an empty hand can: what is made first, else what has not been used yet. */
    public boolean take(ServerLevel level, Player player) {
        long now = level.getGameTime();
        List<ItemStack> out = new ArrayList<>();
        if (!output.isEmpty()) {
            out.add(output);
            output = ItemStack.EMPTY;
        } else {
            for (int i = 0; i < held.size(); i++) {
                Held h = held.get(i);
                if (!h.free() && !h.result().isEmpty() && h.ready() <= now) {
                    out.add(h.result());
                    held.set(i, Held.NONE);
                }
            }
        }
        if (out.isEmpty()) {
            for (int i = held.size() - 1; i >= 0 && out.isEmpty(); i--) {
                if (!held.get(i).free()) {
                    out.add(held.get(i).item());
                    held.set(i, Held.NONE);
                }
            }
        }
        if (out.isEmpty() && !bottles.isEmpty()) {
            out.add(bottles);
            bottles = ItemStack.EMPTY;
        }
        if (out.isEmpty()) {
            return false;
        }
        for (ItemStack stack : out) {
            ItemStack given = stack.copy();
            if (player == null || !player.getInventory().add(given)) {
                Block.popResource(level, worldPosition.above(), given);
            }
        }
        dirty = true;
        sound(level, SoundEvents.ITEM_PICKUP);
        update(level);
        return true;
    }

    void tick(ServerLevel level) {
        long now = level.getGameTime();
        finish(level);
        if (!press() && held.stream().anyMatch(h -> !h.free() && h.ready() > 0 && h.ready() <= now)) {
            Visuals.dried(level, worldPosition);
            ScriptEvents.fire("dry", "x", worldPosition.getX(), "y", worldPosition.getY(), "z", worldPosition.getZ());
        }
        schedule(level);
        update(level);
    }

    /** Moves a finished batch to the output, once there is room for it. */
    private void finish(ServerLevel level) {
        if (making.isEmpty() || done > level.getGameTime() || !fits(making)) {
            return;
        }
        ScriptEvents.fire("press", "x", worldPosition.getX(), "y", worldPosition.getY(), "z", worldPosition.getZ(), "result",
                BuiltInRegistries.ITEM.getKey(making.getItem()).toString(), "count", making.getCount());
        if (output.isEmpty()) {
            output = making;
        } else {
            output.grow(making.getCount());
        }
        making = ItemStack.EMPTY;
        used.clear();
        dirty = true;
        sound(level, SoundEvents.BOTTLE_FILL);
        setChanged();
    }

    private boolean fits(ItemStack result) {
        return output.isEmpty() || ItemStack.isSameItemSameComponents(output, result)
                && output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    /** Acts on what hoppers and pipes did: they only move stacks, so work starts here. */
    static void serverTick(Level level, BlockPos pos, BlockState state, StationBlockEntity station) {
        if (station.dirty && level instanceof ServerLevel server) {
            station.automate(server);
            // what automating changed itself is already seen to
            station.dirty = false;
        }
        // a running batch is heard every second; halfway between, so never on top of the sound that started it
        long left = station.done - level.getGameTime();
        if (!station.making.isEmpty() && left > 0 && left % 20 == 10 && level instanceof ServerLevel server) {
            station.sound(server, Sounds.PRESS_WORKING.get());
        }
    }

    private void automate(ServerLevel level) {
        finish(level);
        if (press()) {
            ItemStack in = fruit();
            if (making.isEmpty() && !in.isEmpty() && !bottles.isEmpty()) {
                for (ProcessRecipe recipe : Processes.of(level, true)) {
                    if (recipe.ingredient().test(in) && in.getCount() >= recipe.count()
                            && recipe.container().map(c -> c.test(bottles)).orElse(false)) {
                        ItemStack result = graded(recipe.result().create(), List.of(in));
                        List<ItemStack> batch = List.of(in.copyWithCount(recipe.count()), bottles.copyWithCount(1));
                        bottles.shrink(1);
                        spend(in, recipe.count());
                        start(level, recipe, result, batch);
                        return;
                    }
                }
            } else if (making.isEmpty() && !in.isEmpty()) {
                Processes.of(level, true).stream()
                        .filter(r -> r.container().isEmpty() && r.ingredient().test(in) && in.getCount() >= r.count()).findFirst()
                        .ifPresent(r -> {
                            ItemStack result = graded(r.result().create(), List.of(in));
                            List<ItemStack> batch = List.of(in.copyWithCount(r.count()));
                            spend(in, r.count());
                            start(level, r, result, batch);
                        });
            }
        } else {
            for (int i = 0; i < held.size(); i++) {
                Held h = held.get(i);
                if (!h.free() && h.ready() == 0) {
                    var recipe = Processes.drying(level, h.item());
                    if (recipe.isPresent() && h.item().getCount() >= recipe.get().count()) {
                        if (h.item().getCount() > recipe.get().count()) {
                            Block.popResource(level, worldPosition, h.item().split(h.item().getCount() - recipe.get().count()));
                        }
                        held.set(i, drying(level, recipe.get(), h.item()));
                        sound(level, Game.woodPlace());
                    }
                }
            }
        }
        schedule(level);
        update(level);
    }

    private ItemStack fruit() {
        return held.isEmpty() ? ItemStack.EMPTY : held.getFirst().item();
    }

    private void spend(ItemStack in, int count) {
        in.shrink(count);
        if (in.isEmpty()) {
            held.clear();
        }
    }

    private void update(ServerLevel level) {
        setChanged();
        int stage;
        if (press()) {
            stage = !making.isEmpty() ? 2 : held.isEmpty() && output.isEmpty() ? 0 : 1;
        } else {
            long now = level.getGameTime();
            List<Held> pieces = held.stream().filter(h -> !h.free()).toList();
            stage = pieces.isEmpty() ? 0 : pieces.stream().anyMatch(h -> h.ready() == 0 || h.ready() > now) ? 1 : 2;
        }
        BlockState state = level.getBlockState(worldPosition);
        if (state.getBlock() instanceof StationBlock && state.getValue(StationBlock.STAGE) != stage) {
            level.setBlock(worldPosition, state.setValue(StationBlock.STAGE, stage), 3);
        }
    }

    private void sound(ServerLevel level, SoundEvent sound) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    @Override
    public int getContainerSize() {
        return press() ? 3 : Math.max(Settings.rackSlots.get(), held.size());
    }

    @Override
    public boolean isEmpty() {
        return output.isEmpty() && bottles.isEmpty() && held.stream().allMatch(Held::free);
    }

    /** The live stack, as a hopper grows it in place. A rack slot shows the dried piece once it is ready. */
    @Override
    public ItemStack getItem(int slot) {
        if (press()) {
            return slot == FRUIT ? fruit() : slot == BOTTLE ? bottles : slot == OUTPUT ? output : ItemStack.EMPTY;
        }
        if (slot >= held.size() || held.get(slot).free()) {
            return ItemStack.EMPTY;
        }
        Held h = held.get(slot);
        return level != null && h.ready() > 0 && h.ready() <= level.getGameTime() ? h.result() : h.item();
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack stack = getItem(slot);
        ItemStack taken = stack.isEmpty() || count <= 0 ? ItemStack.EMPTY : stack.split(count);
        if (!taken.isEmpty()) {
            if (press() && slot == FRUIT && stack.isEmpty()) {
                held.clear();
            }
            setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, Integer.MAX_VALUE);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        // a pipe may compare the count of what it passed in
        stack = stack.copy();
        if (press()) {
            if (slot == FRUIT) {
                held.clear();
                if (!stack.isEmpty()) {
                    held.add(new Held(stack, 0, ItemStack.EMPTY));
                }
            } else if (slot == BOTTLE) {
                bottles = stack;
            } else if (slot == OUTPUT) {
                output = stack;
            }
        } else if (stack.isEmpty()) {
            if (slot < held.size()) {
                Held h = held.get(slot);
                // a dried piece taken leaves its slot spent; anything else leaves it empty
                boolean dried = level != null && h.ready() > 0 && h.ready() <= level.getGameTime();
                held.set(slot, dried ? new Held(h.item(), h.ready(), ItemStack.EMPTY) : Held.NONE);
            }
        } else if (slot < held.size() && held.get(slot).ready() > 0 && level instanceof ServerLevel server
                && Processes.drying(server, stack).isEmpty()) {
            // a pipe putting a dried piece back after only trying to take it
            Held h = held.get(slot);
            set(slot, new Held(h.item(), h.ready(), stack));
        } else {
            set(slot, new Held(stack, 0, ItemStack.EMPTY));
        }
        setChanged();
    }

    /** Sends what it holds to everyone who can see it; the game sends it once a tick however often this is asked. */
    @Override
    public void setChanged() {
        super.setChanged();
        dirty = true;
        if (level instanceof ServerLevel server && !isRemoved()) {
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The press holds one batch of fruit ahead; a rack slot holds one piece's worth. */
    @Override
    public int getMaxStackSize(ItemStack stack) {
        if (level instanceof ServerLevel server) {
            int batch = Processes.of(server, press()).stream().filter(r -> r.ingredient().test(stack)).mapToInt(ProcessRecipe::count)
                    .max().orElse(0);
            if (batch > 0) {
                return batch;
            }
        }
        return stack.getMaxStackSize();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        // a vanilla hopper asks this before topping a stack up, but not getMaxStackSize, so the limits are kept here
        // a waiting hopper asks every tick, so the slot is looked at before any recipe
        if (press() ? slot != FRUIT && slot != BOTTLE : slot >= Settings.rackSlots.get() || slot < held.size()
                && !held.get(slot).free() && held.get(slot).ready() != 0) {
            return false;
        }
        if (!press()) {
            var recipe = Processes.drying(server, stack);
            return recipe.isPresent() && slot < Settings.rackSlots.get() && (slot >= held.size() || held.get(slot).free()
                    || held.get(slot).ready() == 0 && held.get(slot).item().getCount() < recipe.get().count());
        }
        List<ProcessRecipe> recipes = Processes.of(server, true);
        return slot == FRUIT ? (fruit().isEmpty() || ItemStack.isSameItemSameComponents(fruit(), stack) && fruit().getCount() < getMaxStackSize(stack))
                && recipes.stream().anyMatch(r -> r.ingredient().test(stack))
                : slot == BOTTLE && recipes.stream().anyMatch(r -> r.container().map(c -> c.test(stack)).orElse(false));
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (press()) {
            return side == Direction.DOWN ? PRESS_OUT.clone() : PRESS_IN.clone();
        }
        return java.util.stream.IntStream.range(0, getContainerSize()).toArray();
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != Direction.DOWN && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (side != Direction.DOWN) {
            return false;
        }
        if (press()) {
            return slot == OUTPUT;
        }
        return level != null && slot < held.size() && !held.get(slot).free() && held.get(slot).ready() > 0
                && held.get(slot).ready() <= level.getGameTime();
    }

    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return canTakeItemThroughFace(slot, stack, Direction.DOWN);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        held.clear();
        bottles = ItemStack.EMPTY;
        output = ItemStack.EMPTY;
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
        if (level == null) {
            return;
        }
        long now = level.getGameTime();
        for (Held h : held) {
            if (!h.free()) {
                Block.popResource(level, pos, h.ready() > 0 && h.ready() <= now ? h.result().copy() : h.item().copy());
            }
        }
        Block.popResource(level, pos, bottles.copy());
        Block.popResource(level, pos, output.copy());
        // a finished batch comes out; one under way gives back what went into it
        if (!making.isEmpty()) {
            if (done <= now) {
                Block.popResource(level, pos, making.copy());
            } else {
                used.forEach(stack -> Block.popResource(level, pos, stack.copy()));
            }
        }
        clearContent();
        used.clear();
        making = ItemStack.EMPTY;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        held.clear();
        input.read("held", Held.CODEC.listOf()).ifPresent(held::addAll);
        bottles = input.read("bottles", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.output = input.read("output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        dirty = true;
        making = input.read("making", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        used.clear();
        input.read("used", ItemStack.CODEC.listOf()).ifPresent(used::addAll);
        done = input.getLongOr("done", 0L);
        ticks = input.getIntOr("ticks", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("held", Held.CODEC.listOf(), List.copyOf(held));
        output.store("bottles", ItemStack.OPTIONAL_CODEC, bottles);
        output.store("output", ItemStack.OPTIONAL_CODEC, this.output);
        output.store("making", ItemStack.OPTIONAL_CODEC, making);
        output.store("used", ItemStack.CODEC.listOf(), List.copyOf(used));
        output.putLong("done", done);
        output.putInt("ticks", ticks);
    }
}
