package dev.foliagereborn;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FoliageReborn.ID, value = Dist.CLIENT)
public final class ForgeEvents {
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        while (FoliageScreen.OPEN.consumeClick()) {
            if (mc.level != null && mc.screen == null) mc.setScreen(new FoliageScreen(null));
        }
        FoliageScreen.tickReload();
        WindShader.checkBinding();
        ClientContacts.tick();
        ClientLod.tick();
        RainDrips.tick();
    }

    @SubscribeEvent
    public static void stage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) WindShader.stage(true);
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) WindShader.stage(false);
    }
}
