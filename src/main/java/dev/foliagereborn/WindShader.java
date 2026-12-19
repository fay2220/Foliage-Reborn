package dev.foliagereborn;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL20;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Only the stock cutout shaders use this code. Shader packs own their terrain and shadow passes. */
@Mod.EventBusSubscriber(modid = FoliageReborn.ID, value = Dist.CLIENT)
public final class WindShader {
    private static final Logger LOG = LoggerFactory.getLogger(FoliageReborn.ID);
    private static final boolean DISABLED = Boolean.getBoolean("foliagereborn.disableWind");
    private static final int SLOTS = 128;
    private static volatile Atlas atlas;
    private static boolean terrain;
    private static boolean reported;

    // Index the outer sprites by 64-texel tiles. The shader checks the real
    // bounds too, so neighboring atlas entries cannot inherit motion.
    private record Atlas(float width, float height, float[] bounds) {}

    static void setSprites(Set<TextureAtlasSprite> sprites) {
        if (DISABLED || sprites.isEmpty()) {
            atlas = null;
            return;
        }
        var first = sprites.iterator().next();
        int width = Math.round(first.contents().width() / (first.getU1() - first.getU0()));
        int height = Math.round(first.contents().height() / (first.getV1() - first.getV0()));
        float[] bounds = new float[SLOTS * 4];
        int count = 0;
        for (var sprite : sprites) {
            if (!sprite.contents().name().getNamespace().equals(FoliageReborn.ID)) continue;
            // Only the top edge moves. A custom atlas may split that edge across tiles.
            int y = sprite.getY() / 64;
            int end = (sprite.getX() + sprite.contents().width() - 1) / 64;
            for (int x = sprite.getX() / 64; x <= end; x++) {
                int index = (x + 31 * y) & (SLOTS - 1);
                int probes = 0;
                while (bounds[index * 4 + 2] != 0 && ++probes < SLOTS) {
                    index = (index + 1) & (SLOTS - 1);
                }
                if (probes == SLOTS) {
                    LOG.warn("Leaf atlas exceeds wind lookup capacity, using static foliage");
                    atlas = null;
                    return;
                }
                bounds[index * 4] = sprite.getU0();
                bounds[index * 4 + 1] = sprite.getV0();
                bounds[index * 4 + 2] = sprite.getU1();
                bounds[index * 4 + 3] = sprite.getV1();
            }
            count++;
        }
        atlas = new Atlas(width / 64f, height / 64f, bounds);
        LOG.info("Foliage Reborn wind atlas: {} sprays, {} x {}", count, width, height);
    }

    public static String inject(String source, boolean embeddium) {
        if (DISABLED || source == null) return source;
        String position = embeddium ? "vec3 position = _vert_position + translation;" : "vec3 pos = Position + ChunkOffset;";
        int main = source.indexOf("void main() {");
        int offset = source.indexOf(position);
        if (main < 0 || offset < main || source.contains("frWind")) return source;
        try (var stream = WindShader.class.getResourceAsStream("/assets/foliagereborn/shaders/wind.glsl")) {
            if (stream == null) return source;
            String function = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            String call = embeddium
                    ? "position += frWind(position, _vert_tex_diffuse_coord, float(_vert_tex_light_coord.y));"
                    : "pos += frWind(pos, UV0, float(UV2.y));";
            int end = offset + position.length();
            return source.substring(0, main) + function + "\n" + source.substring(main, end)
                    + "\n    " + call + source.substring(end);
        } catch (IOException error) {
            LOG.warn("Unable to load foliage wind, keeping original shader", error);
            return source;
        }
    }

    @SubscribeEvent
    public static void stage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) terrain = true;
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) terrain = false;
    }

    // Owned by a shader instance. A relink creates a new binding even if GL reuses the program ID.
    public static final class Binding {
        private int program, wind, eyeOffset, tiles, sprays;
        private Atlas uploaded;

        public void apply(int id) {
            if (DISABLED || id <= 0) return;
            if (program != id) {
                program = id;
                uploaded = null;
                wind = GL20.glGetUniformLocation(id, "frWeather");
                if (wind >= 0) {
                    eyeOffset = GL20.glGetUniformLocation(id, "frEye");
                    tiles = GL20.glGetUniformLocation(id, "frTiles");
                    sprays = GL20.glGetUniformLocation(id, "frSprays[0]");
                }
            }
            if (wind < 0) return;
            Atlas current = atlas;
            var mc = Minecraft.getInstance();
            var level = mc.level;
            if (!terrain || current == null || level == null || !level.dimensionType().hasSkyLight()) {
                GL20.glUniform4f(wind, 0, 0, 0, 0);
                return;
            }
            if (uploaded != current) {
                GL20.glUniform2f(tiles, current.width, current.height);
                GL20.glUniform4fv(sprays, current.bounds);
                uploaded = current;
                if (!reported) {
                    LOG.info("Foliage Reborn wind active on terrain program {}", id);
                    reported = true;
                }
            }
            float partial = mc.getFrameTime();
            var eye = mc.gameRenderer.getMainCamera().getPosition();
            // All wave frequencies are integer multiples of these two periods.
            float phase = (level.getGameTime() % 1200 + partial) * (float) (Math.PI / 600);
            GL20.glUniform4f(wind, phase, level.getRainLevel(partial), level.getThunderLevel(partial), 1);
            GL20.glUniform2f(eyeOffset, (float) (eye.x % 256), (float) (eye.z % 256));
        }
    }

    private WindShader() {}
}
