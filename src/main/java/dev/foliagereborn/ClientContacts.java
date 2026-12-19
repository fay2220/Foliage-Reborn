package dev.foliagereborn;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FoliageReborn.ID, value = Dist.CLIENT)
public final class ClientContacts {
    static final ContactField FIELD = new ContactField();
    private static ClientLevel world;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        while (FoliageScreen.OPEN.consumeClick()) {
            if (mc.level != null && mc.screen == null) mc.setScreen(new FoliageScreen(null));
        }
        if (world != mc.level) {
            world = mc.level;
            FIELD.clear();
        }
        if (WindShader.DISABLED || world == null || mc.isPaused() || mc.getCameraEntity() == null) return;
        boolean players = FoliageConfig.PLAYERS.get();
        boolean mobs = FoliageConfig.MOBS.get();
        if ((!players && !mobs) || FoliageConfig.BEND.get() == 0) {
            FIELD.clear();
            return;
        }
        FIELD.tick(FoliageConfig.RECOVERY.get(), players, mobs);
        var camera = mc.gameRenderer.getMainCamera();
        var eye = camera.isInitialized() ? camera.getPosition() : mc.getCameraEntity().getEyePosition();
        int range = FoliageConfig.RANGE.get();
        for (var e : world.getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye).inflate(range))) {
            boolean player = e instanceof Player;
            if (!(player ? players : mobs && e instanceof Mob) || !e.isAlive() || e.isSpectator()) continue;
            var box = e.getBoundingBox();
            var center = box.getCenter();
            double distance = eye.distanceToSqr(center);
            if (distance > range * range) continue;
            FIELD.move(e.getId(), player, center.x, center.y, center.z, e.getX() - e.xo, e.getY() - e.yo,
                    e.getZ() - e.zo, Math.min(3f, e.getBbWidth()), Math.min(5f, e.getBbHeight()), distance);
        }
    }

    private ClientContacts() {}
}
