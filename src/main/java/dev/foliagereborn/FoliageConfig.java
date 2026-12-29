package dev.foliagereborn;

import net.minecraftforge.common.ForgeConfigSpec;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Set;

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
    static { BUILDER.pop().push("canopy"); }
    static final ForgeConfigSpec.BooleanValue SMALL_CARDS = BUILDER.comment(
            "Use smaller leaf sprays. May leave more gaps and increase rendering cost.").define("smallCards", false);
    static final Slider DENSITY = slider("density", "Optional foliage in percent.", 100, 0, 120, 5);
    static final Slider CLUSTER = slider("clustering", "Pull sprays toward the block center.", 100, 50, 150, 5);
    static final Slider SIZE = slider("size", "Outer spray size in percent.", 100, 75, 120, 5);
    static final Slider YAW = slider("rotation", "Rotate sprays around the vertical axis in degrees.", 0, -180, 180, 5);
    static final Slider TILT = slider("tilt", "Positive angles lower the outer tips in degrees.", 0, -30, 30, 1);
    static final Slider BRANCHES = slider("cherryBranches", "Percentage of exposed cherry sprays with sparse blossoms.", 65, 0, 100, 5);
    static final Slider BRANCH_CHANCE = slider("branchChance",
            "Chance per enabled leaf block to show a twig with bark. 0 disables these twigs, 20 is about one in five, "
            + "100 selects every block. Visual only. Cherry branches is a separate setting.", 20, 0, 100, 1);
    static { BUILDER.pop().push("rain"); }
    static final ForgeConfigSpec.BooleanValue RAIN = BUILDER.comment("Water drops from wet leaf tips during and after rain.")
            .define("enabled", true);
    static final EnumMap<SprigMeshes.Style, ForgeConfigSpec.BooleanValue> LEAVES = new EnumMap<>(SprigMeshes.Style.class);
    static final ForgeConfigSpec.BooleanValue BOP;
    static final EnumMap<SprigMeshes.Bop, ForgeConfigSpec.BooleanValue> BOP_LEAVES = new EnumMap<>(SprigMeshes.Bop.class);
    static volatile Set<SprigMeshes.Bop> availableBop = Set.of();
    static {
        BUILDER.pop().push("leaves");
        for (var style : SprigMeshes.Style.values()) {
            LEAVES.put(style, BUILDER.define(style.name().toLowerCase(Locale.ROOT), true));
        }
        BUILDER.pop();
        if (FoliageReborn.hasBop()) {
            BUILDER.push("biomesoplenty");
            BOP = BUILDER.comment("Use regular Foliage Reborn sprays for supported Biomes O' Plenty leaves.")
                    .define("enabled", true);
            for (var tree : SprigMeshes.Bop.values()) {
                BOP_LEAVES.put(tree, BUILDER.define(tree.key, true));
            }
            BUILDER.pop();
        } else {
            BOP = null;
        }
    }

    record Shape(int density, int clustering, int size, int rotation, int tilt, int branches, int branchChance, boolean smallCards) {
        static Shape read() {
            return new Shape(DENSITY.get(), CLUSTER.get(), SIZE.get(), YAW.get(), TILT.get(), BRANCHES.get(), BRANCH_CHANCE.get(),
                    Boolean.parseBoolean(System.getProperty("foliagereborn.smallCards", Boolean.toString(SMALL_CARDS.get()))));
        }
    }
    static final ForgeConfigSpec SPEC = BUILDER.build();

    record Slider(ForgeConfigSpec.IntValue value, int min, int max, int step) {
        int get() { return value.get(); }
    }

    private static Slider slider(String key, String description, int initial, int min, int max, int step) {
        return new Slider(BUILDER.comment(description).defineInRange(key, initial, min, max), min, max, step);
    }

    static boolean loaded() { return SPEC.isLoaded(); }

    static boolean enabled(LeafSpecies species) {
        return species.bop() == null ? LEAVES.get(species.style()).get()
                : BOP.get() && BOP_LEAVES.get(species.bop()).get();
    }

    private FoliageConfig() {}
}
