package com.itmecasey.heirloomorchards;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloomorchards.ModInfo;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
// core-bypass: BarelyCorePayloads sends vanilla CustomPacketPayload types; this only declares ours
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * The press and rack recipe types. The game does not send custom recipes to clients, so the server sends them itself, for the
 * blocks to answer a click and for recipe viewers to show. Scripts add and remove recipes here too.
 */
public final class Processes {
    static Supplier<RecipeType<ProcessRecipe>> PRESSING;
    static Supplier<RecipeType<ProcessRecipe>> DRYING;
    static Supplier<RecipeSerializer<ProcessRecipe>> PRESSING_SERIALIZER;
    static Supplier<RecipeSerializer<ProcessRecipe>> DRYING_SERIALIZER;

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

    // core-bypass: BarelyCorePayloads sends vanilla CustomPacketPayload types; this only declares ours
    public record Sync(List<Entry> entries) implements CustomPacketPayload {
        // core-bypass: BarelyCorePayloads sends vanilla CustomPacketPayload types; this only declares ours
        static final CustomPacketPayload.Type<Sync> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "processes"));
        static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.of((buf, sync) -> {
            buf.writeVarInt(sync.entries.size());
            for (Entry entry : sync.entries) {
                ResourceLocation.STREAM_CODEC.encode(buf, entry.id);
                buf.writeBoolean(entry.recipe.pressing());
                stream(entry.recipe.pressing()).encode(buf, entry.recipe);
            }
        }, buf -> {
            int n = buf.readVarInt();
            if (n < 0 || n > 10_000) {
                throw new IllegalArgumentException("too many process recipes: " + n);
            }
            List<Entry> entries = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                ResourceLocation id = ResourceLocation.STREAM_CODEC.decode(buf);
                entries.add(new Entry(id, stream(buf.readBoolean()).decode(buf)));
            }
            return new Sync(entries);
        });

        @Override
        // core-bypass: BarelyCorePayloads sends vanilla CustomPacketPayload types; this only declares ours
        public CustomPacketPayload.Type<Sync> type() {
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
        BarelyCoreEvents.datapackSync(player -> BarelyCorePayloads.sendToPlayer(player, new Sync(all(player.level().getServer()))));
        BarelyCoreEvents.serverStarted(started -> server = started);
        BarelyCoreEvents.serverStopping(stopping -> server = null);
    }

    private static RecipeSerializer<ProcessRecipe> serializer(boolean pressing) {
        MapCodec<ProcessRecipe> codec = codec(pressing);
        StreamCodec<RegistryFriendlyByteBuf, ProcessRecipe> stream = stream(pressing);
        return new RecipeSerializer<>() {
            @Override
            public MapCodec<ProcessRecipe> codec() {
                return codec;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, ProcessRecipe> streamCodec() {
                return stream;
            }
        };
    }

    private static Supplier<RecipeType<ProcessRecipe>> type(String path) {
        return BarelyCoreRegistrations.register(ModInfo.ID, Registries.RECIPE_TYPE, path, name -> new RecipeType<ProcessRecipe>() {
            @Override
            public String toString() {
                return name.toString();
            }
        });
    }

    private static MapCodec<ProcessRecipe> codec(boolean pressing) {
        return RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ProcessRecipe::ingredient),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(ProcessRecipe::count),
                Ingredient.CODEC_NONEMPTY.optionalFieldOf("container").forGetter(ProcessRecipe::container),
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(ProcessRecipe::result),
                Codec.intRange(0, 1_000_000).optionalFieldOf("time", 0).forGetter(ProcessRecipe::time))
                .apply(i, (ingredient, count, container, result, time) -> new ProcessRecipe(pressing, ingredient, count, container, result, time)));
    }

    private static StreamCodec<RegistryFriendlyByteBuf, ProcessRecipe> stream(boolean pressing) {
        return StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, ProcessRecipe::ingredient,
                ByteBufCodecs.VAR_INT, ProcessRecipe::count,
                ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC), ProcessRecipe::container,
                ItemStackTemplate.STREAM_CODEC, ProcessRecipe::result,
                ByteBufCodecs.VAR_INT, ProcessRecipe::time,
                (ingredient, count, container, result, time) -> new ProcessRecipe(pressing, ingredient, count, container, result, time));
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
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            if (holder.value() instanceof ProcessRecipe recipe) {
                map.put(holder.id(), recipe);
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
