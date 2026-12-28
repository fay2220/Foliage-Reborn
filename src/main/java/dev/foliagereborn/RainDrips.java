package dev.foliagereborn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Sample loaded columns near the camera on the client thread, even when the camera is under a tree. */
public final class RainDrips {
    private static final int RADIUS = 10;
    private static final int WIDTH = RADIUS * 2 + 1;
    private static final int COLUMNS_PER_TICK = 16;
    private static final int DRAIN_TICKS = 200;
    private static final int MAX_DROPS = 40;
    private static final RandomSource RANDOM = RandomSource.create();
    private static final ResourceLocation WATER = ResourceLocation.tryBuild("minecraft", "drip_fall");
    private static final List<LeafDrop> active = new ArrayList<>(MAX_DROPS);
    // Ring indexed by world column. Verify the full position before reusing a wet entry.
    private static final BlockPos[] wet = new BlockPos[WIDTH * WIDTH];
    private static ClientLevel world;
    private static int cursor;
    private static int remaining;

    public static boolean hasCanopy(BlockState state) {
        return ClientModels.supports(state)
                && Minecraft.getInstance().getBlockRenderer().getBlockModel(state) instanceof LeafModel;
    }

    static void clear() {
        active.forEach(LeafDrop::remove);
        active.clear();
        Arrays.fill(wet, null);
        remaining = 0;
    }

    static void tick() {
        var mc = Minecraft.getInstance();
        if (mc.level != world) {
            world = mc.level;
            clear();
        }
        if (world == null || mc.isPaused() || mc.getCameraEntity() == null) return;
        if (!FoliageConfig.RAIN.get()) return;
        var camera = mc.gameRenderer.getMainCamera();
        var eye = camera.isInitialized() ? camera.getPosition() : mc.getCameraEntity().getEyePosition();
        if (!active.isEmpty()) active.removeIf(drop -> drop.expired(eye, RADIUS));
        boolean raining = world.isRaining();
        if (raining) remaining = DRAIN_TICKS;
        else if (remaining == 0) return;

        float chance = (raining ? 0.40f : 0.40f * remaining / DRAIN_TICKS);
        int emitted = 0;
        for (int i = 0; i < COLUMNS_PER_TICK; i++) {
            // Coprime stride visits all 441 offsets without sweeping in visible rows.
            cursor = (cursor + 137) % wet.length;
            int x = Mth.floor(eye.x) + cursor % WIDTH - RADIUS;
            int z = Mth.floor(eye.z) + cursor / WIDTH - RADIUS;
            int slot = Math.floorMod(x, WIDTH) + WIDTH * Math.floorMod(z, WIDTH);
            if (!raining && wet[slot] == null) continue;
            if (!world.hasChunkAt(new BlockPos(x, Mth.floor(eye.y), z))) continue;
            BlockPos base = exposedBase(x, z, eye, raining);
            if (raining) wet[slot] = base;
            if (base == null || !base.equals(wet[slot]) || emitted >= 2 || active.size() >= MAX_DROPS
                    || RANDOM.nextFloat() >= chance) continue;
            if (emit(mc, base, eye)) emitted++;
        }
        if (!raining && --remaining == 0) Arrays.fill(wet, null);
    }

    private static BlockPos exposedBase(int x, int z, Vec3 eye, boolean raining) {
        int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        if (y < eye.y - RADIUS || y > eye.y + RADIUS + 16) return null;
        var top = new BlockPos(x, y, z);
        var pos = top.below();
        if (!world.getBlockState(pos).is(BlockTags.LEAVES)) return null;
        if (raining ? !world.isRainingAt(top)
                : world.getBiome(top).value().getPrecipitationAt(top) != Biome.Precipitation.RAIN) return null;

        // Follow a continuous stack only. A roof, log, gap or water interrupts the path.
        for (int depth = 0; depth < 16; depth++) {
            var state = world.getBlockState(pos);
            if (!state.is(BlockTags.LEAVES) || !state.getFluidState().isEmpty()) return null;
            var below = pos.below();
            if (world.getBlockState(below).isAir()) {
                if (eye.distanceToSqr(x + 0.5, pos.getY(), z + 0.5) > RADIUS * RADIUS) return null;
                return ClientModels.supports(state) ? pos : null;
            }
            pos = below;
        }
        return null;
    }

    private static boolean emit(Minecraft mc, BlockPos base, Vec3 eye) {
        var state = world.getBlockState(base);
        if (!(mc.getBlockRenderer().getBlockModel(state) instanceof LeafModel model)) return false;
        Vec3 tip = findTip(model.geometry(world, base, state), base);
        if (tip == null || eye.distanceToSqr(tip) > RADIUS * RADIUS) return false;
        var atlas = mc.getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
        if (!(atlas instanceof TextureAtlas particles)) return false;
        var drop = new LeafDrop(world, tip, particles.getSprite(WATER));
        active.add(drop);
        mc.particleEngine.add(drop);
        return true;
    }

    // Each folded wing is a parallelogram followed by its reversed face.
    // Sample the baked UVs so a transparent corner cannot become a drip point.
    private static Vec3 findTip(List<BakedQuad> quads, BlockPos base) {
        float low = -0.025f;
        Vec3 tip = null;
        for (int i = 0; i < quads.size(); i += 2) {
            var quad = quads.get(i);
            var sprite = quad.getSprite();
            var pixels = sprite.contents();
            int[] data = quad.getVertices();
            for (int row = 0; row < 16; row++) {
                float t = (row + RANDOM.nextFloat()) / 16;
                for (int column = 0; column < 8; column++) {
                    float s = (column + RANDOM.nextFloat()) / 8;
                    float y = sample(data, QuadLayout.POSITION + 1, s, t);
                    if (y >= low) continue;
                    float x = sample(data, QuadLayout.POSITION, s, t);
                    float z = sample(data, QuadLayout.POSITION + 2, s, t);
                    if (x < 0.03f || x > 0.97f || z < 0.03f || z > 0.97f) continue;
                    float u = sample(data, QuadLayout.UV0, s, t);
                    float v = sample(data, QuadLayout.UV0 + 1, s, t);
                    int px = (int) ((u - sprite.getU0()) / (sprite.getU1() - sprite.getU0()) * pixels.width());
                    int py = (int) ((v - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * pixels.height());
                    if (QuadLayout.transparent(pixels, px, py)) continue;
                    low = y;
                    tip = new Vec3(base.getX() + x, base.getY() + y, base.getZ() + z);
                }
            }
        }
        return tip;
    }

    private static float sample(int[] data, int offset, float s, float t) {
        float a = Float.intBitsToFloat(data[offset]);
        float b = Float.intBitsToFloat(data[QuadLayout.STRIDE + offset]);
        float d = Float.intBitsToFloat(data[3 * QuadLayout.STRIDE + offset]);
        return a + (b - a) * s + (d - a) * t;
    }

    private RainDrips() {}
}
