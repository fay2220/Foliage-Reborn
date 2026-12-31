package dev.foliagereborn;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

final class FoliageConfig {
    private static final java.nio.file.Path FILE = FabricLoader.getInstance().getConfigDir().resolve("foliagereborn.properties");
    private static final Properties DATA = new Properties();

    static {
        if (Files.exists(FILE)) {
            try (var in = Files.newInputStream(FILE)) {
                DATA.load(in);
            } catch (IOException | IllegalArgumentException ex) {
                org.slf4j.LoggerFactory.getLogger("foliagereborn").warn("Cannot read foliage settings", ex);
            }
        }
    }

    record Toggle(String key, boolean getDefault) {
        Toggle {
            String stored = DATA.getProperty(key);
            if (!"false".equalsIgnoreCase(stored) && !"true".equalsIgnoreCase(stored)) {
                DATA.setProperty(key, Boolean.toString(getDefault));
            }
        }
        boolean get() { return Boolean.parseBoolean(DATA.getProperty(key)); }
        void set(boolean value) { DATA.setProperty(key, Boolean.toString(value)); }
    }

    record Slider(String key, int getDefault, int min, int max, int step) {
        Slider {
            int value = getDefault;
            try { value = Integer.parseInt(DATA.getProperty(key)); }
            catch (NumberFormatException ignored) {}
            DATA.setProperty(key, Integer.toString(Math.max(min, Math.min(max, value))));
        }
        int get() { return Integer.parseInt(DATA.getProperty(key)); }
        void set(int value) { DATA.setProperty(key, Integer.toString(value)); }
    }

    static final Toggle PLAYERS = new Toggle("players", true);
    static final Toggle MOBS = new Toggle("mobs", true);
    static final Slider BEND = new Slider("strength", 100, 0, 200, 5);
    static final Slider REACH = new Slider("reach", 90, 25, 150, 5);
    static final Slider RECOVERY = new Slider("recovery", 12, 3, 40, 1);
    static final Slider RANGE = new Slider("range", 16, 4, 32, 1);
    static final Toggle WIND = new Toggle("enabled", true);
    static final Toggle WEATHER = new Toggle("weather", true);
    static final Slider POWER = new Slider("windStrength", 100, 0, 200, 5);
    static final Slider DISTANCE = new Slider("distance", 96, 16, 160, 4);
    static {
        if (Boolean.parseBoolean((String) DATA.remove("smallCards")))
            DATA.putIfAbsent("leafSize", Integer.toString(LeafSize.LEGACY_SMALL));
    }
    static final Slider LEAF_SIZE = new Slider("leafSize", LeafSize.NORMAL, LeafSize.MIN, LeafSize.NORMAL, LeafSize.STEP);
    static { LEAF_SIZE.set(LeafSize.snap(LEAF_SIZE.get())); }
    static final Slider DENSITY = new Slider("density", 100, 0, 120, 5);
    static final Slider CLUSTER = new Slider("clustering", 100, 50, 150, 5);
    static final Slider SIZE = new Slider("size", 100, 75, 120, 5);
    static final Slider YAW = new Slider("rotation", 0, -180, 180, 5);
    static final Slider TILT = new Slider("tilt", 0, -30, 30, 1);
    static final Slider BRANCHES = new Slider("cherryBranches", 65, 0, 100, 5);
    static final Slider BRANCH_CHANCE = new Slider("branchChance", 20, 0, 100, 1);

    static final Toggle RAIN = new Toggle("rainDrips", true);
    static final Toggle BOP = new Toggle("bop.enabled", true);
    static final Toggle BOP_GLOBAL = new Toggle("bop.useGlobalSize", true);
    static final Slider BOP_SIZE = new Slider("bop.leafSize", LeafSize.NORMAL, LeafSize.MIN, LeafSize.NORMAL, LeafSize.STEP);
    static final java.util.EnumMap<SprigMeshes.Bop, Toggle> BOP_LEAVES = new java.util.EnumMap<>(SprigMeshes.Bop.class);
    static final java.util.EnumMap<SprigMeshes.Style, Toggle> LEAVES = new java.util.EnumMap<>(SprigMeshes.Style.class);
    static {
        for (var style : SprigMeshes.Style.values()) LEAVES.put(style, new Toggle("leaf." + style.name().toLowerCase(java.util.Locale.ROOT), true));
        if (FabricLoader.getInstance().isModLoaded("biomesoplenty")) {
            for (var tree : SprigMeshes.Bop.values()) BOP_LEAVES.put(tree, new Toggle("bop.leaf." + tree.key, true));
        }
        BOP_SIZE.set(LeafSize.snap(BOP_SIZE.get()));
    }

    record Shape(int density, int clustering, int size, int rotation, int tilt, int branches, int branchChance,
                 int leafSize, int bopSize) {
        static Shape read() {
            int percent = LeafSize.effective(LEAF_SIZE.get());
            return new Shape(DENSITY.get(), CLUSTER.get(), SIZE.get(), YAW.get(), TILT.get(), BRANCHES.get(), BRANCH_CHANCE.get(),
                    percent, BOP_GLOBAL.get() ? percent : LeafSize.snap(BOP_SIZE.get()));
        }
    }

    static { if (!Files.exists(FILE)) save(); }

    static boolean loaded() { return true; }

    static void save() {
        try (var out = Files.newOutputStream(FILE)) {
            DATA.store(out, "Foliage Reborn - press F8 in game to edit");
        } catch (IOException ex) {
            org.slf4j.LoggerFactory.getLogger("foliagereborn").warn("Cannot save foliage settings", ex);
        }
    }
}
