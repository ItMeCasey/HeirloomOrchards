package com.itmecasey.heirloomorchards;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloomorchards.ModInfo;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * The press and rack recipe types. The game does not send custom recipes to clients, so the server sends them itself, for the
 * blocks to answer a click and for recipe viewers to show. Scripts add and remove recipes here too.
 */
public final class Processes {
    static Supplier<RecipeType<StoredRecipe>> PRESSING;
    static Supplier<RecipeType<StoredRecipe>> DRYING;
    static Supplier<RecipeSerializer<StoredRecipe>> PRESSING_SERIALIZER;
    static Supplier<RecipeSerializer<StoredRecipe>> DRYING_SERIALIZER;

    /** A recipe with its id. */
    public record Entry(ResourceLocation id, ProcessRecipe recipe) {
    }

    /** What the server last sent this client. */
    private static volatile List<Entry> received = List.of();
    /** A recipe a script added, and which script engine it came from. */
    private record Scripted(String source, ProcessRecipe recipe) {
    }

    /** Recipes scripts added, by id, and ids they took away with the engine that did. */
    private static final Map<ResourceLocation, Scripted> ADDED = new LinkedHashMap<>();
    private static final Map<ResourceLocation, String> REMOVED = new LinkedHashMap<>();
    private static MinecraftServer server;

    public record Sync(List<Entry> entries) implements BarelyCorePayload {
        static final PayloadType<Sync> TYPE = new PayloadType<>(com.itmecasey.heirloomorchards.Ids.of(ModInfo.ID, "processes"));
        static final PayloadCodec<Sync> CODEC = PayloadCodec.of((buf, sync) -> {
            buf.writeVarInt(sync.entries.size());
            for (Entry entry : sync.entries) {
                buf.writeResourceLocation(entry.id);
                buf.writeBoolean(entry.recipe.pressing());
                write(buf, entry.recipe);
            }
        }, buf -> {
            int n = buf.readVarInt();
            if (n < 0 || n > 10_000) {
                throw new IllegalArgumentException("too many process recipes: " + n);
            }
            List<Entry> entries = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                ResourceLocation id = buf.readResourceLocation();
                entries.add(new Entry(id, read(buf, buf.readBoolean())));
            }
            return new Sync(entries);
        });

        @Override
        public PayloadType<Sync> type() {
            return TYPE;
        }
    }

    private Processes() {
    }

    static void register() {
        PRESSING = type("pressing");
        DRYING = type("drying");
        PRESSING_SERIALIZER = BarelyCoreRegistrations.register(ModInfo.ID, Registries.RECIPE_SERIALIZER, "pressing",
                name -> serializer(true));
        DRYING_SERIALIZER = BarelyCoreRegistrations.register(ModInfo.ID, Registries.RECIPE_SERIALIZER, "drying",
                name -> serializer(false));
        BarelyCorePayloads.playToClient(Sync.TYPE, Sync.CODEC, (sync, player) -> received = List.copyOf(sync.entries()));
        BarelyCoreEvents.datapackSync(player -> BarelyCorePayloads.sendToPlayer(player, new Sync(all(player.server))));
        BarelyCoreEvents.serverStarted(started -> server = started);
        BarelyCoreEvents.serverStopping(stopping -> server = null);
    }

    private static Supplier<RecipeType<StoredRecipe>> type(String path) {
        return BarelyCoreRegistrations.register(ModInfo.ID, Registries.RECIPE_TYPE, path, name -> new RecipeType<StoredRecipe>() {
            @Override
            public String toString() {
                return name.toString();
            }
        });
    }

    private static RecipeSerializer<StoredRecipe> serializer(boolean pressing) {
        return new RecipeSerializer<>() {
            @Override
            public StoredRecipe fromJson(ResourceLocation id, JsonObject json) {
                JsonObject made = GsonHelper.getAsJsonObject(json, "result");
                ResourceLocation item = com.itmecasey.heirloomorchards.Ids.of(GsonHelper.getAsString(made, made.has("id") ? "id" : "item"));
                ItemStack result = new ItemStack(BuiltInRegistries.ITEM.getOptional(item)
                        .orElseThrow(() -> new IllegalArgumentException("unknown item " + item)), GsonHelper.getAsInt(made, "count", 1));
                return new StoredRecipe(id, new ProcessRecipe(pressing, Ingredient.fromJson(json.get("ingredient")),
                        GsonHelper.getAsInt(json, "count", 1),
                        json.has("container") ? Optional.of(Ingredient.fromJson(json.get("container"))) : Optional.empty(),
                        new ItemStackTemplate(result), GsonHelper.getAsInt(json, "time", 0)));
            }

            @Override
            public StoredRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
                return new StoredRecipe(id, read(buf, pressing));
            }

            @Override
            public void toNetwork(FriendlyByteBuf buf, StoredRecipe stored) {
                write(buf, stored.recipe());
            }
        };
    }

    private static void write(FriendlyByteBuf buf, ProcessRecipe recipe) {
        recipe.ingredient().toNetwork(buf);
        buf.writeVarInt(recipe.count());
        buf.writeBoolean(recipe.container().isPresent());
        recipe.container().ifPresent(c -> c.toNetwork(buf));
        buf.writeItem(recipe.result().stack());
        buf.writeVarInt(recipe.time());
    }

    private static ProcessRecipe read(FriendlyByteBuf buf, boolean pressing) {
        Ingredient ingredient = Ingredient.fromNetwork(buf);
        int count = buf.readVarInt();
        Optional<Ingredient> container = buf.readBoolean() ? Optional.of(Ingredient.fromNetwork(buf)) : Optional.empty();
        ItemStackTemplate result = new ItemStackTemplate(buf.readItem());
        return new ProcessRecipe(pressing, ingredient, count, container, result, buf.readVarInt());
    }

    /** The last list built, until the data packs are reloaded or a script changes a recipe. */
    private static List<Entry> kept;
    private static Object keptFor;

    /** Every press and rack recipe the server has: the datapack's, less what scripts removed, plus what they added. */
    public static List<Entry> all(MinecraftServer server) {
        synchronized (ADDED) {
            if (kept != null && keptFor == server.getRecipeManager()) {
                return kept;
            }
        }
        Map<ResourceLocation, ProcessRecipe> map = new LinkedHashMap<>();
        for (Object recipe : server.getRecipeManager().getRecipes()) {
            if (recipe instanceof StoredRecipe stored) {
                map.put(stored.id(), stored.recipe());
            }
        }
        synchronized (ADDED) {
            REMOVED.keySet().forEach(map::remove);
            ADDED.forEach((id, added) -> map.put(id, added.recipe()));
        }
        synchronized (ADDED) {
            keptFor = server.getRecipeManager();
            kept = map.entrySet().stream().map(e -> new Entry(e.getKey(), e.getValue())).toList();
            return kept;
        }
    }

    /** The recipes known on this side. */
    public static List<Entry> known(Level level) {
        return level instanceof ServerLevel server ? all(server.getServer()) : received;
    }

    /** The recipes a client's recipe viewer shows. */
    public static List<Entry> received() {
        return received;
    }

    static List<ProcessRecipe> of(Level level, boolean pressing) {
        return known(level).stream().map(Entry::recipe).filter(r -> r.pressing() == pressing).toList();
    }

    static Optional<ProcessRecipe> drying(Level level, net.minecraft.world.item.ItemStack stack) {
        return of(level, false).stream().filter(r -> r.ingredient().test(stack)).findFirst();
    }

    public static void add(String source, ResourceLocation id, ProcessRecipe recipe) {
        synchronized (ADDED) {
            kept = null;
            REMOVED.remove(id);
            ADDED.put(id, new Scripted(source, recipe));
        }
        resend();
    }

    public static void remove(String source, ResourceLocation id) {
        synchronized (ADDED) {
            kept = null;
            ADDED.remove(id);
            REMOVED.put(id, source);
        }
        resend();
    }

    /** Drops one engine's script changes, before its scripts load again. */
    public static void clearScripted(String source) {
        synchronized (ADDED) {
            kept = null;
            ADDED.values().removeIf(added -> added.source().equals(source));
            REMOVED.values().removeIf(source::equals);
        }
        resend();
    }

    private static void resend() {
        MinecraftServer running = server;
        if (running != null) {
            running.execute(() -> BarelyCorePayloads.sendToAll(running, new Sync(all(running))));
        }
    }
}
