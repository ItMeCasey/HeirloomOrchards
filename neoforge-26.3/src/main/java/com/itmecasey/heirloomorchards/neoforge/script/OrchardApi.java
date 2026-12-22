package com.itmecasey.heirloomorchards.neoforge.script;

import com.itmecasey.heirloomorchards.neoforge.Content;
import com.itmecasey.heirloomorchards.neoforge.FruitBlock;
import com.itmecasey.heirloomorchards.neoforge.ProcessRecipe;
import com.itmecasey.heirloomorchards.neoforge.Processes;
import com.itmecasey.heirloomorchards.neoforge.Tending;
import com.itmecasey.heirloomorchards.neoforge.TreeBlockEntity;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;

/** The {@code HeirloomOrchards} object scripts see: events, reads of trees and stations, and press and rack recipes. */
public final class OrchardApi {
    /** Which script engine this object was handed to. */
    private final String source;

    public OrchardApi(String source) {
        this.source = source;
    }

    /** Drops the listeners and recipe changes this engine's scripts made, before they load again. */
    public void reload() {
        ScriptEvents.clear(source);
        Processes.clearScripted(source);
    }

    /** Listens to {@code pick}, {@code grow}, {@code press} or {@code dry}. False for any other name. */
    public boolean on(String event, Consumer<Map<String, Object>> listener) {
        return ScriptEvents.on(source, event, listener);
    }

    /** What is known of the sapling or fruit at a place, or null when there is none. */
    public Map<String, Object> treeAt(ServerLevel level, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!(level.getBlockEntity(pos) instanceof TreeBlockEntity tree)) {
            return null;
        }
        Map<String, Object> read = new LinkedHashMap<>();
        read.put("block", BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString());
        if (level.getBlockState(pos).getBlock() instanceof FruitBlock) {
            read.put("ripe", level.getBlockState(pos).getValue(FruitBlock.STAGE) == FruitBlock.RIPE);
        }
        read.put("yield", tree.traits().yield());
        read.put("speed", tree.traits().speed());
        read.put("flavor", tree.traits().flavor());
        read.put("hardiness", tree.traits().hardiness());
        read.put("age", tree.age(level));
        read.put("size", tree.size());
        read.put("pruned", tree.prunedUntil() > level.getGameTime());
        return read;
    }

    /** Shakes the tree whose trunk is here; returns how many fruit dropped. */
    public int shake(ServerLevel level, int x, int y, int z) {
        return Tending.shake(level, new BlockPos(x, y, z));
    }

    /** Adds or replaces a press recipe. A {@code container} of "" means none. */
    public void addPressing(String id, String ingredient, int count, String container, String result, int resultCount) {
        add(true, id, ingredient, count, container, result, resultCount);
    }

    public void addDrying(String id, String ingredient, String result, int resultCount) {
        add(false, id, ingredient, 1, "", result, resultCount);
    }

    /** Removes a press or rack recipe by its id. */
    public void removeRecipe(String id) {
        try {
            Processes.remove(source, Identifier.parse(id));
        } catch (RuntimeException e) {
            System.out.println("[heirloomorchards] script: cannot remove " + id + ": " + e.getMessage());
        }
    }

    private void add(boolean pressing, String id, String ingredient, int count, String container, String result, int resultCount) {
        try {
            Optional<Ingredient> holds = container == null || container.isEmpty() ? Optional.empty() : Optional.of(Ingredient.of(item(container)));
            Processes.add(source, Identifier.parse(id), new ProcessRecipe(pressing, Ingredient.of(item(ingredient)), Math.max(1, count), holds,
                    new ItemStackTemplate(item(result), Math.max(1, resultCount)), 0));
        } catch (RuntimeException e) {
            System.out.println("[heirloomorchards] script: cannot add " + id + ": " + e.getMessage());
        }
    }

    /** An item by id; a name without a namespace is this mod's. */
    private static Item item(String name) {
        Item item = Content.item(name);
        if (item == net.minecraft.world.item.Items.AIR) {
            throw new IllegalArgumentException("no item " + name);
        }
        return item;
    }
}
