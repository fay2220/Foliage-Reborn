package dev.foliagereborn;

/** Equal widths after spacing, with spare pixels distributed across the row. */
record CompatibilityRow(int width, int count) {
    private static final int GAP = 6;

    int start(int index) {
        return index * (width + GAP) / count;
    }

    int span(int index) {
        return start(index + 1) - start(index) - GAP;
    }
}
