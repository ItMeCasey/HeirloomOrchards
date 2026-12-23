package com.itmecasey.heirloomorchards.neoforge;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * What a press or a rack holds, as the items themselves.
 *
 * <p>The press has the fruit in its slatted basket, squashed in rising juice while it presses; bottles of what it made on the
 * front ledge, containers waiting on the west ledge and fruit waiting behind a running batch on the east one. The rack has each
 * piece lying on its shelves, fresh until it is dried.
 */
final class StationRenderer implements BlockEntityRenderer<StationBlockEntity, StationRenderer.State> {
    /** The most of one stack drawn in a row on a ledge. */
    private static final int LEDGE = 3;
    private static final Identifier JUICE = Identifier.withDefaultNamespace("textures/block/white_concrete.png");
    /** The rack's six places: the upper shelf first, as it is seen best. */
    private static final float[][] RACK = {{4.5F, 13.5F, 4.5F}, {11.5F, 13.5F, 8}, {4.5F, 13.5F, 11.5F},
            {11.5F, 6.5F, 4.5F}, {4.5F, 6.5F, 8}, {11.5F, 6.5F, 11.5F}};
    private static final float[][] BASKET = {{6, 6}, {10, 10}, {10, 6}, {6, 10}};
    private static final Map<Item, Integer> COLORS = new ConcurrentHashMap<>();

    static final class State extends BlockEntityRenderState {
        final Shown shown = new Shown();
    }

    private final ItemModelResolver items;

    StationRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(StationBlockEntity station, State state, float partialTicks, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(station, state, partialTicks, camera, breaking);
        state.shown.clear();
        if (((StationBlock) station.getBlockState().getBlock()).press()) {
            press(station, state.shown, partialTicks);
        } else {
            rack(station, state.shown);
        }
    }

    private void rack(StationBlockEntity station, Shown shown) {
        Level level = station.getLevel();
        for (int slot = 0; slot < RACK.length; slot++) {
            ItemStack piece = station.getItem(slot);
            float[] at = RACK[slot];
            for (int i = 0; i < Math.min(piece.getCount(), LEDGE); i++) {
                // each lies on the one under it, turned a little, so they read as a small pile
                shown.item(items, level, piece, at[0] + i * 0.5F, at[1] + 0.2F + i * 0.4F, at[2], 6, i * 30, true, 1);
            }
        }
    }

    private void press(StationBlockEntity station, Shown shown, float partialTicks) {
        Level level = station.getLevel();
        ItemStack fruit = station.getItem(0);
        ItemStack bottles = station.getItem(1);
        ItemStack output = station.getItem(2);
        List<ItemStack> batch = station.batch();
        boolean pressing = !batch.isEmpty();
        if (pressing) {
            float progress = station.progress(partialTicks);
            ItemStack in = batch.getFirst();
            // under the lid, spreading as they are crushed
            for (int i = 0; i < Math.min(in.getCount(), BASKET.length); i++) {
                shown.item(items, level, in, BASKET[i][0], 4.0F, BASKET[i][1], 4.5F + progress, 35 + i * 90, false, 0.4F);
            }
            int color = color(in);
            shown.liquid(JUICE, color, 4.05F, 3.0F, 4.05F, 11.95F, 3.15F + progress * 1.2F, 11.95F);
            shown.liquid(JUICE, color, 6.0F, 2.0F, 13.0F, 10.0F, 2.5F, 13.5F + progress * 2.5F);
        } else {
            for (int i = 0; i < Math.min(fruit.getCount(), BASKET.length); i++) {
                shown.item(items, level, fruit, BASKET[i][0], 6.0F, BASKET[i][1], 6, 35 + i * 90, false, 1);
            }
        }
        // the front ledge: what has been made, then the container being filled
        float[][] front = {{8, 14.3F}, {4.5F, 14.8F}, {11.5F, 14.8F}};
        int made = Math.min(output.getCount(), pressing ? LEDGE - 1 : LEDGE);
        for (int i = 0; i < made; i++) {
            shown.item(items, level, output, front[i][0], 4.75F, front[i][1], 5.5F, 0, false, 1);
        }
        if (batch.size() > 1) {
            shown.item(items, level, batch.get(1), front[made][0], 5.25F, front[made][1], 5.5F, 0, false, 1);
        }
        for (int i = 0; i < Math.min(bottles.getCount(), LEDGE); i++) {
            shown.item(items, level, bottles, 1.5F, 4.5F, 5 + i * 3, 5, 90, false, 1);
        }
        if (pressing) {
            for (int i = 0; i < Math.min(fruit.getCount(), LEDGE); i++) {
                shown.item(items, level, fruit, 14.5F, 4.5F, 5 + i * 3, 5, 90, false, 1);
            }
        }
    }

    /** The color of what a fruit presses into: the average of its icon's colored pixels. */
    private static int color(ItemStack fruit) {
        return COLORS.computeIfAbsent(fruit.getItem(), item -> {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            Identifier texture = Identifier.fromNamespaceAndPath(id.getNamespace(), "textures/item/" + id.getPath() + ".png");
            var resource = Minecraft.getInstance().getResourceManager().getResource(texture);
            if (resource.isEmpty()) {
                return 0xC8782A;
            }
            try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
                long red = 0, green = 0, blue = 0, total = 0;
                for (int x = 0; x < image.getWidth(); x++) {
                    for (int y = 0; y < image.getHeight(); y++) {
                        int pixel = image.getPixel(x, y);
                        int r = pixel >> 16 & 255, g = pixel >> 8 & 255, b = pixel & 255;
                        // the more colorful a pixel the more it counts, so outlines and shine hardly do
                        long weight = (pixel >>> 24) < 128 ? 0 : Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
                        red += r * weight;
                        green += g * weight;
                        blue += b * weight;
                        total += weight;
                    }
                }
                return total == 0 ? 0xC8782A : (int) (red / total << 16 | green / total << 8 | blue / total);
            } catch (IOException e) {
                return 0xC8782A;
            }
        });
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        state.shown.submit(pose, collector, state.lightCoords, 0);
    }
}
