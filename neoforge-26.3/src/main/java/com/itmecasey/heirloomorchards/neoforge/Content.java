package com.itmecasey.heirloomorchards.neoforge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.flora.BarelyCoreFlora;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import com.itmecasey.heirloomorchards.ModInfo;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Direction;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/** Registers everything listed in {@code content.json}, which scripts/gen_assets.py writes from the art. Saplings and fruit grow; the rest is looks. */
public final class Content {
    public static final List<Supplier<Block>> BLOCKS = new ArrayList<>();
    public static final List<Supplier<Item>> ITEMS = new ArrayList<>();

    private Content() {
    }

    public static void register() {
        JsonObject content = read();
        // items with a block id that is not their own (signs on walls) are placed by the standing sign's item
        for (JsonElement element : content.getAsJsonArray("blocks")) {
            JsonObject entry = element.getAsJsonObject();
            String id = entry.get("id").getAsString();
            String type = entry.get("type").getAsString();
            int stages = entry.has("stages") ? entry.get("stages").getAsInt() : 1;
            Supplier<Block> block = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK, id,
                    name -> create(id, type, stages, BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, name))));
            BLOCKS.add(block);
            if (type.endsWith("sign")) {
                Woods.remember(type, block);
            }
        }
        for (JsonElement element : content.getAsJsonArray("items")) {
            String id = element.getAsString();
            item(id, properties -> plain(id, properties));
        }
        for (JsonElement element : content.getAsJsonArray("blocks")) {
            JsonObject entry = element.getAsJsonObject();
            String id = entry.get("id").getAsString();
            String type = entry.get("type").getAsString();
            if (!entry.get("item").getAsBoolean()) {
                continue;
            }
            item(id, properties -> {
                Block block = Growth.block(id);
                properties = wooden(type, properties).useBlockDescriptionPrefix();
                return switch (type) {
                    case "sign" -> new StandingAndWallBlockItem(block, Growth.block(id.replace("_sign", "_wall_sign")), Direction.DOWN,
                            properties.stacksTo(16).signText());
                    case "hanging_sign" -> new HangingSignItem(block,
                            Growth.block(id.replace("_hanging_sign", "_wall_hanging_sign")), properties.stacksTo(16).signText());
                    default -> new BlockItem(block, properties);
                };
            });
        }
        // ahead of the stripping, which would end the click before the bark listener heard it
        CinnamonBark.register();
        // an axe strips every log, as it does vanilla ones
        for (JsonElement element : content.getAsJsonArray("blocks")) {
            String id = element.getAsJsonObject().get("id").getAsString();
            if (id.endsWith("_log") && !id.startsWith("stripped_")) {
                String stripped = "stripped_" + id.replace("ancient_", "");
                BarelyCoreFlora.strippable(() -> Growth.block(id), () -> Growth.block(stripped));
            }
        }
        BarelyCoreTabs.register(ModInfo.ID, "main", Component.translatable("itemGroup." + ModInfo.ID),
                () -> item("grafting_knife"), output -> ITEMS.forEach(item -> output.accept(item.get())));
        for (JsonElement element : content.getAsJsonArray("blocks")) {
            JsonObject entry = element.getAsJsonObject();
            String id = entry.get("id").getAsString();
            switch (entry.get("type").getAsString()) {
                case "leaves" -> BarelyCoreFlora.flammable(() -> Growth.block(id), 30, 60);
                case "pillar" -> BarelyCoreFlora.flammable(() -> Growth.block(id), 5, 5);
                case "cube", "stairs", "slab", "fence", "fence_gate" -> BarelyCoreFlora.flammable(() -> Growth.block(id), 5, 20);
                default -> {
                }
            }
        }
    }

    /** Wood burns in a furnace as vanilla wood does. */
    private static Item.Properties wooden(String type, Item.Properties properties) {
        var time = switch (type) {
            case "pillar", "cube", "stairs", "fence", "fence_gate" -> ContextIntProviders.COOKING_TIME_WOOD_BLOCKS;
            case "slab" -> ContextIntProviders.COOKING_TIME_WOOD_SLABS;
            case "button", "sapling" -> ContextIntProviders.COOKING_TIME_DRY_PLANTS;
            case "hanging_sign" -> ContextIntProviders.COOKING_TIME_HANGING_SIGNS;
            case "sign", "door", "trapdoor", "pressure_plate" -> ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE;
            default -> null;
        };
        if (type.equals("sapling") || type.equals("leaves")) {
            properties = properties.compostable(ContextIntProviders.COMPOSTABLE_LOW);
        }
        return time == null ? properties : properties.cookingFuel(time);
    }

    private static Item plain(String id, Item.Properties properties) {
        Foods.Food food = Foods.of(id);
        if (food != null) {
            Consumable.Builder how = food.drink() ? Consumables.defaultDrink() : Consumables.defaultFood();
            properties = properties.food(new FoodProperties(food.nutrition(), food.saturation(), food.drink()), how.build());
            if (food.drink()) {
                Item empty = item(food.empty());
                properties = properties.usingConvertsTo(empty).craftRemainder(empty).stacksTo(16);
            }
            return new FoodItem(food, properties);
        }
        for (String set : Woods.SETS) {
            if (id.equals(set + "_boat")) {
                return new BoatItem(Woods.BOATS.get(set).get(), properties.stacksTo(1).cookingFuel(ContextIntProviders.COOKING_TIME_BOATS));
            }
            if (id.equals(set + "_chest_boat")) {
                return new BoatItem(Woods.CHEST_BOATS.get(set).get(), properties.stacksTo(1).cookingFuel(ContextIntProviders.COOKING_TIME_BOATS));
            }
        }
        return switch (id) {
            case "nut_cracker" -> new ToolItem(properties.stacksTo(1));
            case "grafting_knife" -> new Item(properties.stacksTo(1));
            case "pruning_shears" -> new Item(properties.durability(238));
            case "maple_sap_bucket" -> new Item(properties.craftRemainder(Items.BUCKET).stacksTo(1));
            case "almond_oil", "avocado_oil", "hazelnut_oil", "walnut_oil", "olive_oil" ->
                    new Item(properties.craftRemainder(item("empty_olive_oil")));
            case "coconut_oil" -> new Item(properties.craftRemainder(item("empty_coconut_oil")));
            default -> new Item(properties);
        };
    }

    private static void item(String id, Function<Item.Properties, Item> factory) {
        ITEMS.add(BarelyCoreRegistrations.register(ModInfo.ID, Registries.ITEM, id,
                name -> factory.apply(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, name)))));
    }

    private static Block create(String id, String type, int stages, BlockBehaviour.Properties base) {
        BlockBehaviour.Properties wood = base.strength(2.0F, 3.0F).sound(SoundType.WOOD);
        return switch (type) {
            case "cube" -> new Block(wood);
            case "pillar" -> new RotatedPillarBlock(wood);
            case "sap_tap" -> new SapTapBlock(wood.noOcclusion());
            case "leaves" -> new UntintedParticleLeavesBlock(0.0F, ParticleTypes.CHERRY_LEAVES, AmbientLeavesBlockSoundPlayer.noAmbientSound(),
                    base.strength(0.2F).sound(SoundType.GRASS).randomTicks().noOcclusion());
            case "sapling" -> new OrchardSaplingBlock(Species.valueOf(id.replace("_sapling", "").toUpperCase(java.util.Locale.ROOT)),
                    base.noCollision().instabreak().sound(SoundType.GRASS).noOcclusion().randomTicks());
            case "fruit" -> fruit(id, base.strength(0.2F).sound(SoundType.GRASS).noCollision().noOcclusion());
            case "stairs" -> new StairBlock(Blocks.OAK_PLANKS.defaultBlockState(), wood) { };
            case "slab" -> new SlabBlock(wood);
            case "fence" -> new FenceBlock(wood);
            case "fence_gate" -> new FenceGateBlock(WoodType.OAK, wood);
            case "button" -> new ButtonBlock(BlockSetType.OAK, 30, base.noCollision().strength(0.5F)) { };
            case "pressure_plate" -> new PressurePlateBlock(BlockSetType.OAK, wood.noCollision()) { };
            case "door" -> new DoorBlock(BlockSetType.OAK, wood.noOcclusion()) { };
            case "trapdoor" -> new TrapDoorBlock(BlockSetType.OAK, wood.noOcclusion()) { };
            case "press" -> new StationBlock(true, wood.noOcclusion());
            case "rack" -> new StationBlock(false, wood.noOcclusion());
            case "sign", "wall_sign", "hanging_sign", "wall_hanging_sign" -> Woods.sign(id, type, wood);
            case "banana_stem" -> new BananaStemBlock(base.strength(0.5F).sound(SoundType.GRASS).noOcclusion());
            case "staged" -> StagedBlock.of(stages, wood.noOcclusion());
            case "crop" -> StagedBlock.of(stages, base.noCollision().instabreak().sound(SoundType.GRASS).noOcclusion());
            default -> throw new IllegalStateException("content.json has an unknown block type: " + type);
        };
    }

    private static Block fruit(String id, BlockBehaviour.Properties properties) {
        String name = id.equals("banana_plant") ? "banana" : id.substring("hanging_".length());
        for (Species species : Species.values()) {
            for (Species.Fruit fruit : species.fruits) {
                if (fruit.block().equals(name)) {
                    return new FruitBlock(species, fruit, properties);
                }
            }
        }
        throw new IllegalStateException("no tree bears " + id);
    }

    /** An item by name: this mod's, or with a namespace any other. */
    public static Item item(String name) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(name.contains(":")
                ? net.minecraft.resources.Identifier.parse(name)
                : net.minecraft.resources.Identifier.fromNamespaceAndPath(ModInfo.ID, name));
    }

    private static JsonObject read() {
        String path = "/assets/" + ModInfo.ID + "/content.json";
        try (InputStream in = Content.class.getResourceAsStream(path);
                Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | NullPointerException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}
