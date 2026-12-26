package com.itmecasey.heirloomorchards;

import com.itmecasey.heirloomorchards.ModInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * What is in a tap's pail: sap or latex as high as the tap is full, a filled sap bucket or a lump of resin waiting to be taken,
 * and empty buckets hung on its sides.
 */
final class SapTapRenderer implements BlockEntityRenderer<SapTapBlockEntity> {
    private static final ResourceLocation SAP = ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "textures/block/sap.png");
    private static final ResourceLocation LATEX = ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png");

    SapTapRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SapTapBlockEntity tap, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = tap.getLevel();
        if (level == null) {
            return;
        }
        Shown shown = new Shown();
        // the model is made facing north and turned by the blockstate
        float turn = 180 - tap.getBlockState().getValue(SapTapBlock.FACING).toYRot();
        int stage = tap.getBlockState().getValue(SapTapBlock.STAGE);
        String tree = SapTapBlock.tree(tap.getBlockState(), level, tap.getBlockPos());
        float top = stage == 1 ? 5.0F : 8.5F;
        if (stage > 0 && tree != null) {
            boolean maple = tree.equals("maple");
            shown.liquid(maple ? SAP : LATEX, maple ? 0xFFFFFF : 0xF0EBDC, 5.0F, 2.0F, 4.0F, 11.0F, top, 10.0F);
        }
        ItemStack out = tap.getItem(SapTapBlockEntity.OUTPUT);
        if (tap.holdsSap()) {
            shown.item(level, out, 8, 9, 7.5F, 7, 0, false, 1);
        } else {
            shown.item(level, out, 8, (stage > 0 ? top : 2.0F) + 0.3F, 7, 5, 0, true, 1);
        }
        ItemStack buckets = tap.getItem(SapTapBlockEntity.BUCKET);
        if (buckets.getCount() > 0) {
            shown.item(level, buckets, 3.7F, 5.5F, 7, 5.5F, 90, false, 1);
        }
        if (buckets.getCount() > 1) {
            shown.item(level, buckets, 12.3F, 5.5F, 7, 5.5F, 90, false, 1);
        }
        shown.draw(pose, buffers, level, light, turn);
    }
}
