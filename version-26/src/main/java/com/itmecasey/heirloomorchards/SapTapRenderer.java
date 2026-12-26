package com.itmecasey.heirloomorchards;

import com.itmecasey.heirloomorchards.ModInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * What is in a tap's pail: sap or latex as high as the tap is full, a filled sap bucket or a lump of resin waiting to be taken,
 * and empty buckets hung on its sides.
 */
final class SapTapRenderer implements BlockEntityRenderer<SapTapBlockEntity, SapTapRenderer.State> {
    private static final Identifier SAP = Identifier.fromNamespaceAndPath(ModInfo.ID, "textures/block/sap.png");
    private static final Identifier LATEX = Identifier.withDefaultNamespace("textures/block/white_concrete.png");

    static final class State extends BlockEntityRenderState {
        final Shown shown = new Shown();
        float turn;
    }

    private final ItemModelResolver items;

    SapTapRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SapTapBlockEntity tap, State state, float partialTicks, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(tap, state, partialTicks, camera, breaking);
        Level level = tap.getLevel();
        state.shown.clear();
        if (level == null) {
            return;
        }
        // the model is made facing north and turned by the blockstate
        state.turn = 180 - tap.getBlockState().getValue(SapTapBlock.FACING).toYRot();
        int stage = tap.getBlockState().getValue(SapTapBlock.STAGE);
        String tree = SapTapBlock.tree(tap.getBlockState(), level, tap.getBlockPos());
        float top = stage == 1 ? 5.0F : 8.5F;
        if (stage > 0 && tree != null) {
            boolean maple = tree.equals("maple");
            state.shown.liquid(maple ? SAP : LATEX, maple ? 0xFFFFFF : 0xF0EBDC, 5.0F, 2.0F, 4.0F, 11.0F, top, 10.0F);
        }
        ItemStack out = tap.getItem(SapTapBlockEntity.OUTPUT);
        if (tap.holdsSap()) {
            state.shown.item(items, level, out, 8, 9, 7.5F, 7, 0, false, 1);
        } else {
            state.shown.item(items, level, out, 8, (stage > 0 ? top : 2.0F) + 0.3F, 7, 5, 0, true, 1);
        }
        ItemStack buckets = tap.getItem(SapTapBlockEntity.BUCKET);
        if (buckets.getCount() > 0) {
            state.shown.item(items, level, buckets, 3.7F, 5.5F, 7, 5.5F, 90, false, 1);
        }
        if (buckets.getCount() > 1) {
            state.shown.item(items, level, buckets, 12.3F, 5.5F, 7, 5.5F, 90, false, 1);
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        state.shown.submit(pose, collector, state.lightCoords, state.turn);
    }
}
