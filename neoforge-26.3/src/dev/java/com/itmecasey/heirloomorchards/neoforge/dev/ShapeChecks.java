package com.itmecasey.heirloomorchards.neoforge.dev;

import static com.itmecasey.heirloomorchards.neoforge.dev.SelfTest.check;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.neoforge.BananaStemBlock;
import com.itmecasey.heirloomorchards.neoforge.Content;
import com.itmecasey.heirloomorchards.neoforge.FruitBlock;
import com.itmecasey.heirloomorchards.neoforge.OrchardSaplingBlock;
import com.itmecasey.heirloomorchards.neoforge.SapTapBlock;
import com.itmecasey.heirloomorchards.neoforge.StationBlock;
import com.itmecasey.heirloomorchards.neoforge.Woods;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Every state of every block: the wood parts have oak's shapes, the logs, planks and leaves fill their block, and the blocks
 * with their own models have one box around the body of what the model shows, worked out here again from the model files.
 */
final class ShapeChecks {
    private static final List<String> OAK_PARTS = List.of("stairs", "slab", "fence", "fence_gate", "button", "pressure_plate", "door",
            "trapdoor", "sign", "wall_sign", "hanging_sign", "wall_hanging_sign");

    private ShapeChecks() {
    }

    static void run() {
        List<String> wrong = new ArrayList<>();
        int states = 0;
        for (var supplier : Content.BLOCKS) {
            Block block = supplier.get();
            String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                states++;
                String problem = problem(id, block, state);
                if (problem != null) {
                    wrong.add(id + " " + state.getValues().map(String::valueOf).toList() + ": " + problem);
                }
            }
        }
        wrong.stream().limit(20).forEach(line -> System.out.println("SELFTEST shape " + line));
        check("outlines and collision of all " + states + " block states (" + wrong.size() + " wrong)", wrong.isEmpty());
        check("boats are the size of vanilla boats", Woods.BOATS.values().stream().allMatch(b -> sized(b.get(), EntityTypes.OAK_BOAT))
                && Woods.CHEST_BOATS.values().stream().allMatch(b -> sized(b.get(), EntityTypes.OAK_CHEST_BOAT)));
    }

    private static boolean sized(EntityType<?> boat, EntityType<?> vanilla) {
        return boat.getWidth() == vanilla.getWidth() && boat.getHeight() == vanilla.getHeight();
    }

    private static String problem(String id, Block block, BlockState state) {
        VoxelShape outline = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        VoxelShape solid = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        if ((block instanceof FruitBlock || block instanceof OrchardSaplingBlock) && (outline.toAabbs().size() > 1 || solid.toAabbs().size() > 1)) {
            return "more than one box: " + outline.toAabbs() + " " + solid.toAabbs();
        }
        boolean plant = id.equals("banana_plant");
        if (block instanceof StationBlock || block instanceof SapTapBlock || block instanceof BananaStemBlock) {
            return !solid.toAabbs().equals(outline.toAabbs()) ? "collision is not the outline" : own(id, state, outline);
        }
        if (block instanceof FruitBlock) {
            if (plant ? solid.isEmpty() || solid.bounds().getXsize() > .5 || solid.bounds().minY != 0 : !solid.isEmpty()) {
                return "collision " + solid.toAabbs();
            }
            return own(id, state, outline);
        }
        if (block instanceof OrchardSaplingBlock) {
            if (!solid.isEmpty()) {
                return "a sapling is walked through";
            }
            AABB box = outline.isEmpty() ? null : outline.bounds();
            return box == null || box.minY != 0 || box.getXsize() >= 1 || box.getXsize() != box.getZsize()
                    || Math.abs(box.minX + box.maxX - 1) > 1e-6 ? "outline " + outline.toAabbs() : null;
        }
        String part = id.substring(id.indexOf('_') + 1);
        if (OAK_PARTS.contains(part)) {
            BlockState vanilla = like(BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("oak_" + part)), state);
            return outline.toAabbs().equals(vanilla.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs())
                    && solid.toAabbs().equals(vanilla.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs()) ? null
                    : "not oak's shape: " + outline.toAabbs();
        }
        return Block.isShapeFullBlock(outline) && Block.isShapeFullBlock(solid) ? null : "not a full block: " + outline.toAabbs();
    }

    /** The state of {@code block} with the same property values. */
    private static BlockState like(Block block, BlockState state) {
        BlockState result = block.defaultBlockState();
        for (Property<?> property : state.getProperties()) {
            result = copy(result, state, property);
        }
        return result;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState to, BlockState from, Property<T> property) {
        return to.setValue(property, from.getValue(property));
    }

    /** Against the model: the outline is one box reaching as far as the model's body does on every side, short of a full block. */
    private static String own(String id, BlockState state, VoxelShape outline) {
        if (outline.toAabbs().size() != 1 || Block.isShapeFullBlock(outline)) {
            return "outline " + outline.toAabbs();
        }
        JsonObject variant = null;
        for (Map.Entry<String, JsonElement> entry : json("blockstates/" + id).getAsJsonObject("variants").entrySet()) {
            boolean fits = true;
            for (String pair : entry.getKey().isEmpty() ? new String[0] : entry.getKey().split(",")) {
                String[] side = pair.split("=");
                Property<?> property = state.getBlock().getStateDefinition().getProperty(side[0]);
                fits &= name(state, property).equals(side[1]);
            }
            if (fits) {
                variant = entry.getValue().getAsJsonObject();
            }
        }
        JsonObject model = json("models/" + Identifier.parse(variant.get("model").getAsString()).getPath());
        int turns = variant.has("y") ? variant.get("y").getAsInt() / 90 : 0;
        double[] bounds = {99, 99, 99, -99, -99, -99};
        for (JsonElement element : model.getAsJsonArray("elements")) {
            if (element.getAsJsonObject().has("rotation") || thin(element.getAsJsonObject())) {
                continue;
            }
            for (String end : new String[] {"from", "to"}) {
                JsonArray p = element.getAsJsonObject().getAsJsonArray(end);
                double x = p.get(0).getAsDouble();
                double z = p.get(2).getAsDouble();
                for (int i = 0; i < turns; i++) {
                    double was = x;
                    x = 16 - z;
                    z = was;
                }
                double[] at = {x, p.get(1).getAsDouble(), z};
                for (int axis = 0; axis < 3; axis++) {
                    double v = Math.max(-8, Math.min(24, at[axis]));
                    bounds[axis] = Math.min(bounds[axis], v);
                    bounds[axis + 3] = Math.max(bounds[axis + 3], v);
                }
            }
        }
        if (java.util.Arrays.equals(bounds, new double[] {0, 0, 0, 16, 16, 16})) {
            bounds[4] = 15.9;
        }
        AABB box = outline.bounds();
        double[] got = {box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ};
        for (int i = 0; i < 6; i++) {
            if (Math.abs(got[i] * 16 - bounds[i]) > .11) {
                return "outline " + box + " is not the model's " + java.util.Arrays.toString(bounds);
            }
        }
        return null;
    }

    /** A twig, spike or leaf, which the box leaves out. */
    private static boolean thin(JsonObject element) {
        for (int axis = 0; axis < 3; axis++) {
            if (element.getAsJsonArray("to").get(axis).getAsDouble() - element.getAsJsonArray("from").get(axis).getAsDouble() <= .45) {
                return true;
            }
        }
        return false;
    }

    private static <T extends Comparable<T>> String name(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    private static JsonObject json(String path) {
        try (InputStream in = Content.class.getResourceAsStream("/assets/" + ModInfo.ID + "/" + path + ".json");
                Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
