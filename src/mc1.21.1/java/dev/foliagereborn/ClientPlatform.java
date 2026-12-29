package dev.foliagereborn;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;

final class ClientPlatform {
    static final boolean BOP = true;

    static ModelResourceLocation model(ResourceLocation id) {
        return new ModelResourceLocation(id, "standalone");
    }

    static void background(Screen screen, GuiGraphics graphics, int x, int y, float partial) {
        // Screen.render already draws the background in 1.21.1.
    }

    static float partialTick(Minecraft mc) {
        return mc.getTimer().getGameTimeDeltaPartialTick(false);
    }

    private ClientPlatform() {}
}
