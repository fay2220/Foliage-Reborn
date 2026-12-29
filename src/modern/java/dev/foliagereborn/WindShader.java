package dev.foliagereborn;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

// Extend the stock Globals block at a std140 vec4 boundary. No GL calls or per-frame mesh edits.
public final class WindShader {
    static final boolean DISABLED = Boolean.getBoolean("foliagereborn.disableWind");
    private record Atlas(int w, int h, WindLookup table) {}
    private static volatile Atlas atlas;
    private static volatile boolean injected;
    private static final float[] bodies = new float[32], pushes = new float[32];
    public static final int EXTRA = 16 * (4 + WindLookup.CAPACITY / 2 + 16);
    private static final String FIELDS = """
            vec4 frWeather;
            vec2 frEye;
            float frDistance;
            int frCount;
            ivec4 frTiles;
            ivec4 frSprays[128];
            vec4 frBodies[8];
            vec4 frPush[8];
            float frBend;
            """;

    static void setSprites(Set<TextureAtlasSprite> sprites) {
        var rects = new ArrayList<WindLookup.Rect>();
        int width = 0, height = 0;
        for (var sprite : sprites) {
            int w = sprite.contents().width(), h = sprite.contents().height();
            width = Math.round(w / (sprite.getU1() - sprite.getU0()));
            height = Math.round(h / (sprite.getV1() - sprite.getV0()));
            rects.add(new WindLookup.Rect(sprite.getX(), sprite.getY(), sprite.getX() + w, sprite.getY() + h));
        }
        var table = WindLookup.build(rects);
        atlas = table == null ? null : new Atlas(width, height, table);
        org.slf4j.LoggerFactory.getLogger(FoliageReborn.ID).info("Foliage atlas {} sprays, motion {}",
                sprites.size(), warning() == null ? "ready" : warning());
    }

    static String warning() {
        if (DISABLED) return "motionDisabled";
        if (!injected) return "motionMissing";
        return atlas == null ? "motionAtlas" : null;
    }

    public static ByteBuffer upload(ByteBuffer buf) {
        int start = (buf.limit() + 15) & ~15;
        buf.limit(start + EXTRA).position(start);
        var mc = Minecraft.getInstance();
        var level = mc.level;
        var current = atlas;
        if (level == null || current == null || DISABLED || !injected || !FoliageConfig.loaded()) {
            buf.putLong(0).putLong(0).putLong(0).putLong(0);
            return buf.position(0);
        }
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        var eye = mc.gameRenderer.getMainCamera().position();
        boolean weather = FoliageConfig.WEATHER.get();
        float power = FoliageConfig.WIND.get() && level.dimensionType().hasSkyLight()
                ? FoliageConfig.POWER.get() / 100f : 0;
        int size = ClientContacts.FIELD.write(eye.x, eye.y, eye.z, partial, FoliageConfig.RECOVERY.get(),
                FoliageConfig.REACH.get() / 100f, bodies, pushes);
        buf.putFloat((level.getGameTime() % 1200 + partial) * (float)(Math.PI / 600))
                .putFloat(weather ? level.getRainLevel(partial) : 0)
                .putFloat(weather ? level.getThunderLevel(partial) : 0).putFloat(power);
        buf.putFloat((float)(eye.x % 256)).putFloat((float)(eye.z % 256))
                .putFloat(FoliageConfig.DISTANCE.get()).putInt(size);
        var t = current.table;
        buf.putInt(current.w).putInt(current.h).putInt(t.tile()).putInt(t.probes());
        for (int n : t.bounds()) buf.putInt(n);
        for (float n : bodies) buf.putFloat(n);
        for (float n : pushes) buf.putFloat(n);
        buf.putFloat(0.0028f * FoliageConfig.BEND.get());
        return buf.position(0);
    }

    public static String extend(String source) {
        int begin = source.indexOf("uniform Globals {");
        int end = begin < 0 ? -1 : source.indexOf("};", begin);
        if (end < 0 || source.contains("vec4 frWeather;")) return source;
        return source.substring(0, end) + FIELDS + source.substring(end);
    }

    public static String patch(String source) {
        String target = "vec3 pos = Position + (ChunkPosition - CameraBlockPos) + CameraOffset;";
        source = extend(source);
        if (DISABLED || !source.contains(target) || !source.contains("void main()")
                || !(source.contains("vec4 frWeather;") || source.contains("#include <minecraft:globals.glsl>"))) return source;
        try (var stream = WindShader.class.getResourceAsStream("/assets/foliagereborn/shaders/wind.glsl")) {
            if (stream == null) return source;
            String wind = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            String functions = "#define FR_RECT_PAIRS 128\n" + wind.substring(wind.indexOf("float frFlex")) + "\n";
            injected = true;
            return source.replace("void main()", functions + "void main()")
                    .replace(target, target + "\n    pos += frWind(pos, UV0, float(UV2.y));");
        } catch (java.io.IOException e) {
            org.slf4j.LoggerFactory.getLogger(FoliageReborn.ID).warn("Cannot load wind shader", e);
            return source;
        }
    }
}
