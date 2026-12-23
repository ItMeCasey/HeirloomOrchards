package com.itmecasey.heirloomorchards.neoforge.compat;

import com.itmecasey.heirloomorchards.ModInfo;
import com.itmecasey.heirloomorchards.neoforge.FruitBlock;
import com.itmecasey.heirloomorchards.neoforge.StationBlockEntity;
import com.itmecasey.heirloomorchards.neoforge.TreeBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What an info overlay says about this mod's blocks, worked out on the server and shared by Show Me What This Is and Jade. */
public final class LookAt {
    /** One line: text, a bar when {@code fraction} is not below 0, or an item with its name. */
    public record Row(Component text, float fraction, int color, ItemStack item) {
        public static final StreamCodec<RegistryFriendlyByteBuf, List<Row>> LIST_CODEC = StreamCodec.composite(
                ComponentSerialization.STREAM_CODEC, Row::text, ByteBufCodecs.FLOAT, Row::fraction, ByteBufCodecs.INT, Row::color,
                ItemStack.OPTIONAL_STREAM_CODEC, Row::item, Row::new).apply(ByteBufCodecs.list());

        static Row text(Component text) {
            return new Row(text, -1, 0, ItemStack.EMPTY);
        }

        static Row bar(Component text, double fraction, int color) {
            return new Row(text, (float) Math.min(1.0, fraction), color, ItemStack.EMPTY);
        }

        static Row item(ItemStack stack) {
            return new Row(stack.getHoverName(), -1, 0, stack.copy());
        }
    }

    private LookAt() {
    }

    /** Whether there is anything to ask the server about. */
    public static boolean covers(BlockState state, BlockEntity entity) {
        return entity instanceof TreeBlockEntity || entity instanceof StationBlockEntity;
    }

    public static List<Row> block(Level level, BlockPos pos, BlockEntity entity) {
        List<Row> rows = new ArrayList<>();
        if (entity instanceof TreeBlockEntity tree) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof FruitBlock) {
                rows.add(line(state.getValue(FruitBlock.STAGE) == FruitBlock.RIPE ? "ripe" : "unripe"));
                int age = tree.age(level);
                rows.add(line(age < 0 ? "young" : age > 0 ? "old" : "prime"));
            }
            var traits = tree.traits();
            rows.add(stars("yield", traits.yield()));
            rows.add(stars("speed", traits.speed()));
            rows.add(stars("flavor", traits.flavor()));
            rows.add(stars("hardiness", traits.hardiness()));
        } else if (entity instanceof StationBlockEntity station) {
            station.contents().forEach(stack -> rows.add(Row.item(stack)));
            if (!station.output().isEmpty()) {
                rows.add(Row.item(station.output()));
            }
            if (!station.making().isEmpty()) {
                rows.add(Row.item(station.making()));
            }
        }
        return rows;
    }

    private static Row line(String name) {
        return Row.text(Component.translatable("info." + ModInfo.ID + "." + name));
    }

    private static Row stars(String trait, int stars) {
        return Row.text(Component.translatable("trait." + ModInfo.ID + "." + trait,
                "\u2605".repeat(stars) + "\u2606".repeat(5 - stars)));
    }
}
