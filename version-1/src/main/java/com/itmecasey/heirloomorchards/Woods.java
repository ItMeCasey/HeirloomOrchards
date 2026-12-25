package com.itmecasey.heirloomorchards;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloomorchards.ModInfo;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.HangingSignBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;

/** The signs and boats of the ten wood sets. */
public final class Woods {
    public static final String[] SETS = {"pomewood", "stonefruit", "citrus", "nutwood", "orchardwood", "tropical", "palm", "maple",
            "cinnamon", "rubberwood"};
    private static final Map<String, WoodType> TYPES = new LinkedHashMap<>();
    public static Supplier<BlockEntityType<SignBlockEntity>> SIGN;
    public static Supplier<BlockEntityType<SignBlockEntity>> HANGING_SIGN;
    public static final Map<String, Supplier<EntityType<OrchardBoat>>> BOATS = new LinkedHashMap<>();
    public static final Map<String, Supplier<EntityType<OrchardChestBoat>>> CHEST_BOATS = new LinkedHashMap<>();
    private static final List<Supplier<Block>> SIGNS = new ArrayList<>();
    private static final List<Supplier<Block>> HANGING = new ArrayList<>();

    private Woods() {
    }

    static {
        for (String set : SETS) {
            TYPES.put(set, Game.woodType(ModInfo.ID + ":" + set));
        }
    }

    /** The sign block of a content type ({@code sign}, {@code wall_sign}, ...) for the wood set its id starts with. */
    static Block sign(String id, String type, BlockBehaviour.Properties properties) {
        WoodType wood = TYPES.get(id.substring(0, id.indexOf('_')));
        properties = properties.forceSolidOn().noCollission().strength(1.0F);
        return switch (type) {
            case "sign" -> new Standing(wood, properties);
            case "wall_sign" -> new Wall(wood, properties);
            case "hanging_sign" -> new Ceiling(wood, properties);
            default -> new WallCeiling(wood, properties);
        };
    }

    static void remember(String type, Supplier<Block> block) {
        (type.contains("hanging") ? HANGING : SIGNS).add(block);
    }

    /** The boat entities, ahead of their items: some loaders register on the spot. */
    static void boats() {
        for (String set : SETS) {
            BOATS.put(set, BarelyCoreRegistrations.register(ModInfo.ID, Registries.ENTITY_TYPE, set + "_boat",
                    name -> built(boat((EntityType<OrchardBoat> type, Level level) -> new OrchardBoat(type, level, set)), name.toString())));
            CHEST_BOATS.put(set, BarelyCoreRegistrations.register(ModInfo.ID, Registries.ENTITY_TYPE, set + "_chest_boat",
                    name -> built(boat((EntityType<OrchardChestBoat> type, Level level) -> new OrchardChestBoat(type, level, set)),
                            name.toString())));
        }
    }

    /** On Fabric, Minecraft logs an error for every entity it has no data fixer for; no mod has one, and the other loaders do not check. */
    private static <T extends net.minecraft.world.entity.Entity> EntityType<T> built(EntityType.Builder<T> builder, String name) {
        boolean check = net.minecraft.SharedConstants.CHECK_DATA_FIXER_SCHEMA;
        net.minecraft.SharedConstants.CHECK_DATA_FIXER_SCHEMA = false;
        try {
            return builder.build(name);
        } finally {
            net.minecraft.SharedConstants.CHECK_DATA_FIXER_SCHEMA = check;
        }
    }

    static void register() {
        SIGN = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK_ENTITY_TYPE, "sign",
                name -> BarelyCoreRegistrations.blockEntityType(Sign::new, SIGNS.stream().map(Supplier::get).toArray(Block[]::new)));
        HANGING_SIGN = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK_ENTITY_TYPE, "hanging_sign",
                name -> BarelyCoreRegistrations.blockEntityType(HangingSign::new, HANGING.stream().map(Supplier::get).toArray(Block[]::new)));
    }

    private static <T extends net.minecraft.world.entity.Entity> EntityType.Builder<T> boat(EntityType.EntityFactory<T> factory) {
        return EntityType.Builder.of(factory, MobCategory.MISC).sized(1.375F, 0.5625F).eyeHeight(0.5625F).clientTrackingRange(10);
    }

    private static final class Sign extends SignBlockEntity {
        Sign(BlockPos pos, BlockState state) {
            super(SIGN.get(), pos, state);
        }
    }

    /** A hanging sign block entity of our own type, so the game opens the hanging sign's editor for it. */
    public static final class HangingSign extends HangingSignBlockEntity {
        HangingSign(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        // vanilla's constructor checks the block against its own hanging sign type, not against getType()
        @Override
        public boolean isValidBlockState(BlockState state) {
            return HANGING_SIGN.get().isValid(state);
        }

        @Override
        public BlockEntityType<?> getType() {
            return HANGING_SIGN.get();
        }
    }

    private static final class Standing extends StandingSignBlock {
        Standing(WoodType wood, Properties properties) {
            super(wood, properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Sign(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return createTickerHelper(type, SIGN.get(), SignBlockEntity::tick);
        }
    }

    private static final class Wall extends WallSignBlock {
        Wall(WoodType wood, Properties properties) {
            super(wood, properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Sign(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return createTickerHelper(type, SIGN.get(), SignBlockEntity::tick);
        }
    }

    private static final class Ceiling extends CeilingHangingSignBlock {
        Ceiling(WoodType wood, Properties properties) {
            super(wood, properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new HangingSign(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return createTickerHelper(type, HANGING_SIGN.get(), SignBlockEntity::tick);
        }
    }

    private static final class WallCeiling extends WallHangingSignBlock {
        WallCeiling(WoodType wood, Properties properties) {
            super(wood, properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new HangingSign(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return createTickerHelper(type, HANGING_SIGN.get(), SignBlockEntity::tick);
        }
    }
}
