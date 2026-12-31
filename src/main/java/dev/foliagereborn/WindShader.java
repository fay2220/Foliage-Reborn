package dev.foliagereborn;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.lwjgl.opengl.GL20;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Stock wind plus leaf contact. Shader packs keep their own wind. */
public final class WindShader {
    private static final Logger LOG = LoggerFactory.getLogger(FoliageReborn.ID);
    static final boolean DISABLED = Boolean.getBoolean("foliagereborn.disableWind");
    private static volatile String warning;
    private static volatile Atlas confirmed;
    private static int waiting;
    private static volatile Atlas atlas;
    private static boolean terrain;
    private static final Pattern MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(\\s*(?:void)?\\s*\\)\\s*\\{");
    private static final Pattern INIT = Pattern.compile("\\b_vert_init\\s*\\(\\s*\\)\\s*;");

    private record Atlas(int width, int height, WindLookup lookup) {}

    static void setSprites(Set<TextureAtlasSprite> sprites) {
        var rects = new ArrayList<WindLookup.Rect>();
        int width = 0, height = 0;
        for (var sprite : sprites) {
            if (!sprite.contents().name().getNamespace().equals(FoliageReborn.ID)) continue;
            int w = sprite.contents().width(), h = sprite.contents().height();
            width = Math.round(w / (sprite.getU1() - sprite.getU0()));
            height = Math.round(h / (sprite.getV1() - sprite.getV0()));
            rects.add(new WindLookup.Rect(sprite.getX(), sprite.getY(), sprite.getX() + w, sprite.getY() + h));
        }
        var lookup = DISABLED ? null : WindLookup.build(rects);
        warning = null;
        if (DISABLED) {
            LOG.info("Foliage motion OFF (disableWind JVM flag)");
            warning = "motionDisabled";
        } else if (lookup == null) {
            LOG.warn("Foliage motion OFF (cannot index {} sprites in {} x {} atlas)", rects.size(), width, height);
            warning = "motionAtlas";
        } else {
            LOG.info("Foliage motion awaiting terrain binding ({} sprays, {} x {}, tile {}, probes {})",
                    rects.size(), width, height, lookup.tile(), lookup.probes());
        }
        atlas = lookup == null ? null : new Atlas(width, height, lookup);
    }

    static String warning() {
        return warning;
    }

    // Some renderers compile their programs only on the first world draw.
    private static Atlas checking;

    public static void checkBinding() {
        var current = atlas;
        if (current == null || current == confirmed) return;
        if (checking != current) {
            checking = current;
            waiting = 0;
        }
        var mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null && mc.getOverlay() == null && ++waiting == 200) {
            warning = "motionMissing";
            LOG.warn("Foliage motion unconfirmed after 200 world ticks. No compatible terrain program has bound the leaf uniforms. Check renderer and shader pack versions.");
        }
    }

    public static String inject(String source, boolean embeddium) {
        return inject(source, embeddium, "float(_vert_tex_light_coord.y)");
    }

    public static String injectSodium(String source) {
        // Sodium decodes lightmap coordinates to normalized UVs before the terrain pass.
        return inject(source, true, "_vert_tex_light_coord.y * 256.0");
    }

    private static String inject(String source, boolean embeddium, String skyLight) {
        if (DISABLED || source == null) return source;
        String position = embeddium ? "vec3 position = _vert_position + translation;" : "vec3 pos = Position + ChunkOffset;";
        int main = source.indexOf("void main() {");
        int offset = source.indexOf(position);
        if (main < 0 || offset < main || source.contains("frWind")) return source;
        String call = embeddium
                ? "position += frWind(position, _vert_tex_diffuse_coord, " + skyLight + ");"
                : "pos += frWind(pos, UV0, float(UV2.y));";
        return insert(source, main, offset + position.length(), call);
    }

    // Iris or Oculus has already translated the pack to the chunk vertex layout.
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
            if (stream == null) {
                LOG.warn("Missing wind.glsl, keeping original shader");
                return source;
            }
            String function = new String(stream.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("FR_RECT_PAIRS", Integer.toString(WindLookup.CAPACITY / 2));
            return source.substring(0, main) + function + "\n" + source.substring(main, end)
                    + "\n    " + call + source.substring(end);
        } catch (IOException error) {
            LOG.warn("Unable to load foliage wind, keeping original shader", error);
            return source;
        }
    }

    public static void stage(boolean enabled) {
        terrain = enabled;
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
            if ((!pack && !terrain) || current == null || level == null || !FoliageConfig.loaded()) {
                GL20.glUniform4f(wind, 0, 0, 0, 0);
                GL20.glUniform1i(count, 0);
                return;
            }
            if (uploaded != current) {
                var lookup = current.lookup;
                GL20.glUniform4i(tiles, current.width, current.height, lookup.tile(), lookup.probes());
                GL20.glUniform4iv(sprays, lookup.bounds());
                confirmed = current;
                warning = null;
                uploaded = current;
                LOG.info("Foliage motion OK on {} program {}", pack ? "pack (contact only)" : "terrain", id);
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
