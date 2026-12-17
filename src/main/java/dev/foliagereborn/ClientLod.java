package dev.foliagereborn;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Only the client thread inspects chunks or asks the renderer to rebuild them. */
@Mod.EventBusSubscriber(modid = FoliageReborn.ID, value = Dist.CLIENT)
public final class ClientLod {
    private static final boolean DISABLED = Boolean.getBoolean("foliagereborn.disableLod");
    private static final int UPDATES_PER_TICK = 4;
    private static final Set<SectionPos> PENDING = new LinkedHashSet<>();
    private static ClientLevel world;
    private static volatile LodGrid grid = LodGrid.EMPTY;

    static LodGrid.Detail detail(BlockPos pos) {
        if (DISABLED) return LodGrid.Detail.FULL;
        return grid.at(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (DISABLED || event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (world != mc.level) {
            world = mc.level;
            PENDING.clear();
            grid = LodGrid.EMPTY;
        }
        if (world == null || mc.getCameraEntity() == null) return;
        var camera = mc.gameRenderer.getMainCamera();
        var eye = camera.isInitialized() && camera.getEntity() == mc.getCameraEntity()
                ? camera.getPosition() : mc.getCameraEntity().getEyePosition();
        var old = grid;
        var next = old.moveTo(Mth.floor(eye.x), Mth.floor(eye.y), Mth.floor(eye.z));
        if (next != old) {
            grid = next;
            // Pending work is bounded by the loaded sections, even on teleports.
            PENDING.removeIf(p -> !hasLeaves(p.x(), p.y(), p.z()));
            next.changesFrom(old, (x, y, z) -> {
                if (hasLeaves(x, y, z)) PENDING.add(SectionPos.of(x, y, z));
            });
        }
        var it = PENDING.iterator();
        for (int i = 0; i < UPDATES_PER_TICK && it.hasNext(); i++) {
            var p = it.next();
            it.remove();
            if (hasLeaves(p.x(), p.y(), p.z())) mc.levelRenderer.setSectionDirty(p.x(), p.y(), p.z());
        }
    }

    private static boolean hasLeaves(int x, int y, int z) {
        if (world.isOutsideBuildHeight(y << 4)) return false;
        var chunk = world.getChunkSource().getChunkNow(x, z);
        if (chunk == null) return false;
        var section = chunk.getSection(y - world.getMinSection());
        return !section.hasOnlyAir() && section.maybeHas(ClientModels::supports);
    }
}
