package com.itmecasey.heirloomorchards.neoforge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Items and liquid drawn inside a block, gathered while the block is read and drawn after. Every measure is in pixels of the
 * block, as in its model.
 */
final class Shown {
    private record Item(ItemStackRenderState item, float x, float y, float z, float size, float yaw, boolean flat, float squash) {
    }

    private record Liquid(Identifier texture, int color, float x0, float y0, float z0, float x1, float y1, float z1) {
    }

    private final List<Item> items = new ArrayList<>();
    private final List<Liquid> liquids = new ArrayList<>();

    void clear() {
        items.clear();
        liquids.clear();
    }

    /** One item about its middle: standing, or lying flat. {@code squash} presses it down, 1 for not at all. */
    void item(ItemModelResolver resolver, Level level, ItemStack stack, float x, float y, float z, float size, float yaw,
            boolean flat, float squash) {
        if (stack.isEmpty()) {
            return;
        }
        ItemStackRenderState state = new ItemStackRenderState();
        resolver.updateForTopItem(state, stack, ItemDisplayContext.FIXED, level, null, items.size());
        items.add(new Item(state, x, y, z, size, yaw, flat, squash));
    }

    /** A box of liquid in one color, without its underside. */
    void liquid(Identifier texture, int color, float x0, float y0, float z0, float x1, float y1, float z1) {
        liquids.add(new Liquid(texture, color, x0, y0, z0, x1, y1, z1));
    }

    /** Draws everything, turned about the middle of the block by {@code turn} degrees. */
    void submit(PoseStack pose, SubmitNodeCollector collector, int light, float turn) {
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotateDegrees(Axis.YP, turn);
        pose.translate(-0.5F, 0.0F, -0.5F);
        for (Item it : items) {
            pose.pushPose();
            pose.translate(it.x() / 16, it.y() / 16, it.z() / 16);
            pose.scale(1.0F, it.squash(), 1.0F);
            pose.rotateDegrees(Axis.YP, it.yaw());
            if (it.flat()) {
                pose.rotateDegrees(Axis.XP, 90.0F);
            }
            float size = it.size() / 16;
            pose.scale(size, size, size);
            it.item().submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        for (Liquid liquid : liquids) {
            collector.submitCustomGeometry(pose, RenderTypes.entitySolid(liquid.texture()), (at, buffer) -> box(buffer, at, liquid, light));
        }
        pose.popPose();
    }

    private static void box(VertexConsumer buffer, PoseStack.Pose at, Liquid l, int light) {
        float x0 = l.x0() / 16, y0 = l.y0() / 16, z0 = l.z0() / 16, x1 = l.x1() / 16, y1 = l.y1() / 16, z1 = l.z1() / 16;
        face(buffer, at, l.color(), light, 0, 1, 0, new float[][] {{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}});
        face(buffer, at, l.color(), light, 0, 0, -1, new float[][] {{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}});
        face(buffer, at, l.color(), light, 0, 0, 1, new float[][] {{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}});
        face(buffer, at, l.color(), light, -1, 0, 0, new float[][] {{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}});
        face(buffer, at, l.color(), light, 1, 0, 0, new float[][] {{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}});
    }

    private static void face(VertexConsumer buffer, PoseStack.Pose at, int color, int light, int nx, int ny, int nz,
            float[][] corners) {
        for (int i = 0; i < 4; i++) {
            float[] c = corners[i];
            buffer.addVertex(at, c[0], c[1], c[2]).setColor(color >> 16 & 255, color >> 8 & 255, color & 255, 255)
                    .setUv(i < 2 ? 0.25F : 0.75F, i == 1 || i == 2 ? 0.75F : 0.25F).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light).setNormal(at, nx, ny, nz);
        }
    }
}
