package dev.foliagereborn;

import net.minecraftforge.common.ForgeConfigSpec;

/** The Forge file and the in-game sliders share ranges, defaults and units. */
final class FoliageConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    static { BUILDER.push("interaction"); }
    static final ForgeConfigSpec.BooleanValue PLAYERS = BUILDER.comment("React to nearby moving players.")
            .define("players", true);
    static final ForgeConfigSpec.BooleanValue MOBS = BUILDER.comment("React to nearby moving mobs.")
            .define("mobs", true);
    static final Slider BEND = slider("strength", "Bend strength in percent.", 100, 0, 200, 5);
    static final Slider REACH = slider("reach", "Distance beyond the body in hundredths of a block.", 90, 25, 150, 5);
    static final Slider RECOVERY = slider("recovery", "Return time in game ticks (20 per second).", 12, 3, 40, 1);
    static final Slider RANGE = slider("range", "Track moving entities within this many blocks of the camera.", 16, 4, 32, 1);
    static { BUILDER.pop().push("wind"); }
    static final ForgeConfigSpec.BooleanValue WIND = BUILDER.comment("Use built-in wind when shader packs are off.")
            .define("enabled", true);
    static final ForgeConfigSpec.BooleanValue WEATHER = BUILDER.comment("Increase wind during rain and thunderstorms.")
            .define("weather", true);
    static final Slider POWER = slider("strength", "Wind strength in percent.", 100, 0, 200, 5);
    static final Slider DISTANCE = slider("distance", "Wind fades out by this many blocks.", 96, 16, 160, 4);
    static { BUILDER.pop(); }
    static final ForgeConfigSpec SPEC = BUILDER.build();

    record Slider(ForgeConfigSpec.IntValue value, int min, int max, int step) {
        int get() { return value.get(); }
    }

    private static Slider slider(String key, String description, int initial, int min, int max, int step) {
        return new Slider(BUILDER.comment(description).defineInRange(key, initial, min, max), min, max, step);
    }

    private FoliageConfig() {}
}
