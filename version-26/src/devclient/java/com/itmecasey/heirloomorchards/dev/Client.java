package com.itmecasey.heirloomorchards.dev;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;

/** The client calls the tours make, which Minecraft 26.2 moved. */
final class Client {
    private Client() {
    }

    static void toggleHud() {
        Minecraft.getInstance().gui.hud.toggle();
    }

    static RenderTarget target() {
        return Minecraft.getInstance().gameRenderer.mainRenderTarget();
    }

    static Overlay overlay() {
        return Minecraft.getInstance().gui.overlay();
    }

    static Screen screen() {
        return Minecraft.getInstance().gui.screen();
    }

    static void open(Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }
}
