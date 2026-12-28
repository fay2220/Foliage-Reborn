package dev.foliagereborn;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** A translucent bead using the uncolored particle atlas and the local lightmap. */
final class LeafDrop extends TextureSheetParticle {
    private final int holdTicks;
    private final float size;
    private int trackedTicks;

    LeafDrop(ClientLevel level, Vec3 tip, TextureAtlasSprite sprite) {
        super(level, tip.x, tip.y - 0.025, tip.z);
        setSprite(sprite);
        setSize(0.035f, 0.035f);
        holdTicks = 2 + random.nextInt(5);
        size = 0.092f + 0.036f * random.nextFloat();
        quadSize = size * 0.55f;
        setColor(0.93f, 0.96f, 0.95f);
        setAlpha(0.67f + 0.14f * random.nextFloat());
        lifetime = 40;
        hasPhysics = true;
    }

    boolean expired(Vec3 eye, int radius) {
        // The engine can evict particles before their final tick.
        if (++trackedTicks > lifetime + 1 || eye.distanceToSqr(x, y, z) > radius * radius) remove();
        return !isAlive();
    }

    @Override
    public void tick() {
        if (age < holdTicks) {
            quadSize = size * (0.55f + 0.45f * ++age / holdTicks);
            return;
        }
        gravity = 0.88f;
        super.tick();
        if (onGround || !level.getFluidState(BlockPos.containing(x, y, z)).isEmpty()) remove();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
