package dev.foliagereborn;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL20;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Stock wind plus leaf contact. Shader packs keep their own wind. */
@Mod.EventBusSubscriber(modid = FoliageReborn.ID, value = Dist.CLIENT)
public final class WindShader {
    private static final Logger LOG = LoggerFactory.getLogger(FoliageReborn.ID);
    static final boolean DISABLED = Boolean.getBoolean("foliagereborn.disableWind");
    private static final int SLOTS = 128;
    private static volatile Atlas atlas;
    private static boolean terrain;
    private static final Pattern MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(\\s*(?:void)?\\s*\\)\\s*\\{");
    private static final Pattern INIT = Pattern.compile("\\b_vert_init\\s*\\(\\s*\\)\\s*;");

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
        String call = embeddium
                ? "position += frWind(position, _vert_tex_diffuse_coord, float(_vert_tex_light_coord.y));"
                : "pos += frWind(pos, UV0, float(UV2.y));";
        return insert(source, main, offset + position.length(), call);
    }

    // Oculus has already translated the pack to Embeddium's vertex layout.
    // Move the decoded vertex before the pack reads it, with built-in wind off.
    public static String injectPack(String source) {
        if (DISABLED || source == null || source.contains("frWind")
                || !source.contains("_vert_position") || !source.contains("_vert_tex_diffuse_coord")
                || !source.contains("u_RegionOffset") || !source.contains("_get_draw_translation")
                || !source.contains("_draw_id")) return source;
        var main = MAIN.matcher(source);
        var init = INIT.matcher(source);
        if (!main.find() || !init.find(main.end())) return source;
        return insert(source, main.start(), init.end(),
                "_vert_position += frWind(_vert_position + u_RegionOffset + _get_draw_translation(_draw_id),"
                        + " _vert_tex_diffuse_coord, 0.0);");
    }

    private static String insert(String source, int main, int end, String call) {
        try (var stream = WindShader.class.getResourceAsStream("/assets/foliagereborn/shaders/wind.glsl")) {
            if (stream == null) return source;
            String function = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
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
        private int distance, count, bodies, pushes, bend;
        private final float[] positions = new float[4 * ContactField.LIMIT];
        private final float[] impulses = new float[4 * ContactField.LIMIT];
        private Atlas uploaded;

        public void apply(int id) {
            apply(id, false);
        }

        public void apply(int id, boolean pack) {
            if (DISABLED || id <= 0) return;
            if (program != id) {
                program = id;
                uploaded = null;
                count = GL20.glGetUniformLocation(id, "frCount");
                if (count >= 0) {
                    wind = GL20.glGetUniformLocation(id, "frWeather");
                    distance = GL20.glGetUniformLocation(id, "frDistance");
                    bend = GL20.glGetUniformLocation(id, "frBend");
                    bodies = GL20.glGetUniformLocation(id, "frBodies[0]");
                    pushes = GL20.glGetUniformLocation(id, "frPush[0]");
                    eyeOffset = GL20.glGetUniformLocation(id, "frEye");
                    tiles = GL20.glGetUniformLocation(id, "frTiles");
                    sprays = GL20.glGetUniformLocation(id, "frSprays[0]");
                }
            }
            if (count < 0) return;
            Atlas current = atlas;
            var mc = Minecraft.getInstance();
            var level = mc.level;
            if ((!pack && !terrain) || current == null || level == null || !FoliageConfig.SPEC.isLoaded()) {
                GL20.glUniform4f(wind, 0, 0, 0, 0);
                GL20.glUniform1i(count, 0);
                return;
            }
            if (uploaded != current) {
                GL20.glUniform2f(tiles, current.width, current.height);
                GL20.glUniform4fv(sprays, current.bounds);
                uploaded = current;
                LOG.info("Foliage Reborn interaction active on {} program {}", pack ? "pack" : "terrain", id);
            }
            float partial = ClientPlatform.partialTick(mc);
            var eye = mc.gameRenderer.getMainCamera().getPosition();
            // All wave frequencies are integer multiples of these two periods.
            float phase = (level.getGameTime() % 1200 + partial) * (float) (Math.PI / 600);
            boolean weather = FoliageConfig.WEATHER.get();
            float power = !pack && FoliageConfig.WIND.get() && level.dimensionType().hasSkyLight()
                    ? FoliageConfig.POWER.get() / 100f : 0;
            GL20.glUniform4f(wind, phase, weather ? level.getRainLevel(partial) : 0,
                    weather ? level.getThunderLevel(partial) : 0, power);
            GL20.glUniform1f(distance, FoliageConfig.DISTANCE.get());
            GL20.glUniform2f(eyeOffset, (float) (eye.x % 256), (float) (eye.z % 256));
            int size = ClientContacts.FIELD.write(eye.x, eye.y, eye.z, partial, FoliageConfig.RECOVERY.get(),
                    FoliageConfig.REACH.get() / 100f, positions, impulses);
            GL20.glUniform1i(count, size);
            if (size > 0) {
                GL20.glUniform1f(bend, 0.0028f * FoliageConfig.BEND.get());
                GL20.glUniform4fv(bodies, positions);
                GL20.glUniform4fv(pushes, impulses);
            }
        }
    }

    private WindShader() {}
}
