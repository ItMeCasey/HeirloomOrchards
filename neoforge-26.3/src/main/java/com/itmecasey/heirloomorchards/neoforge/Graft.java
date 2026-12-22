package com.itmecasey.heirloomorchards.neoforge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** Which fruit a cutting carries: the name after {@code hanging_}. Its traits ride beside it in {@link Traits}. */
public record Graft(String fruit) {
    public static final Codec<Graft> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("fruit").forGetter(Graft::fruit))
            .apply(i, Graft::new));
    public static final StreamCodec<ByteBuf, Graft> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(Graft::new, Graft::fruit);

    /** A cutting of this fruit with these traits, naming both on the item. */
    static ItemStack cutting(Species.Fruit fruit, Traits traits) {
        ItemStack stack = new ItemStack(Content.item("graft_cutting"));
        stack.set(OrchardContent.GRAFT.get(), new Graft(fruit.block()));
        stack.set(OrchardContent.TRAITS.get(), traits);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(Content.item(fruit.item()).getDescriptionId())
                .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.WHITE)));
        lines.addAll(traits.lines());
        stack.set(DataComponents.LORE, new ItemLore(lines));
        return stack;
    }
}
