package com.itmecasey.heirloomorchards.neoforge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.heirloomorchards.ModInfo;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The outline and collision of the blocks with their own models, from {@code shapes.json}, which scripts/gen_assets.py takes
 * from the models each blockstate shows.
 */
public final class ModelShapes {
    private static final JsonObject SHAPES = read();
    private static final Map<BlockState, VoxelShape> OUTLINES = new ConcurrentHashMap<>();
    private static final Map<BlockState, VoxelShape> SOLIDS = new ConcurrentHashMap<>();

    private ModelShapes() {
    }

    /** What the state's model shows. */
    static VoxelShape outline(BlockState state) {
        return OUTLINES.computeIfAbsent(state, s -> build(s, ""));
    }

    /** The part of the model that is solid, for a block whose model is not solid all over. */
    static VoxelShape solid(BlockState state) {
        return SOLIDS.computeIfAbsent(state, s -> build(s, "#collision"));
    }

    private static VoxelShape build(BlockState state, String part) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath() + part;
        JsonObject variants = SHAPES.getAsJsonObject(id);
        if (variants == null && !part.isEmpty()) {
            return Shapes.empty();
        }
        if (variants == null) {
            throw new IllegalStateException("shapes.json has nothing for " + id);
        }
        for (Map.Entry<String, JsonElement> variant : variants.entrySet()) {
            if (matches(state, variant.getKey())) {
                VoxelShape shape = Shapes.empty();
                for (JsonElement element : variant.getValue().getAsJsonArray()) {
                    JsonArray b = element.getAsJsonArray();
                    shape = Shapes.or(shape, Block.box(b.get(0).getAsDouble(), b.get(1).getAsDouble(), b.get(2).getAsDouble(),
                            b.get(3).getAsDouble(), b.get(4).getAsDouble(), b.get(5).getAsDouble()));
                }
                return shape.optimize();
            }
        }
        throw new IllegalStateException("shapes.json has no variant of " + id + " for " + state);
    }

    /** Whether a blockstate variant key such as {@code facing=north,stage=2} covers this state. */
    private static boolean matches(BlockState state, String key) {
        for (Property<?> property : state.getProperties()) {
            String value = property.getName() + "=" + name(state, property);
            if (("," + key + ",").contains("," + property.getName() + "=") && !("," + key + ",").contains("," + value + ",")) {
                return false;
            }
        }
        return true;
    }

    private static <T extends Comparable<T>> String name(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    private static JsonObject read() {
        String path = "/assets/" + ModInfo.ID + "/shapes.json";
        try (InputStream in = ModelShapes.class.getResourceAsStream(path);
                Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | NullPointerException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}
