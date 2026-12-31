package dev.foliagereborn;

/** Percentage of both axes of a spray, independent of the outer cluster control. */
final class LeafSize {
    static final int MIN = 50, STEP = 10, NORMAL = 100, LEGACY_SMALL = 60;

    static int snap(int percent) {
        int bounded = Math.max(MIN, Math.min(NORMAL, percent));
        return (bounded + STEP / 2) / STEP * STEP;
    }

    static int effective(int configured) {
        Integer override = Integer.getInteger("foliagereborn.leafSize");
        if (override != null) return snap(override);
        String legacy = System.getProperty("foliagereborn.smallCards");
        if (legacy != null) return Boolean.parseBoolean(legacy) ? LEGACY_SMALL : NORMAL;
        return snap(configured);
    }

    static String hint(int percent) {
        if (percent == NORMAL) return "leafSize.original";
        if (percent >= 70) return "leafSize.fine";
        return "leafSize.open";
    }

    static int color(int percent) {
        return percent >= 70 ? 0xffb0e28d : 0xffffdf80;
    }

    private LeafSize() {}
}
