package dev.foliagereborn;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;

final class ClientPlatform {
    static final boolean BOP = true;

    static ResourceLocation model(ResourceLocation id) {
        return id;
    }

    static void background(Screen screen, GuiGraphics graphics, int x, int y, float partial) {
        screen.renderBackground(graphics);
    }

    static float partialTick(Minecraft mc) {
        return mc.getFrameTime();
    }

    private ClientPlatform() {}
}
