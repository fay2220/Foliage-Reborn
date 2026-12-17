package dev.foliagereborn;

/** Immutable section decisions shared by all terrain workers. Coordinates are in blocks unless noted. */
final class LodGrid {
    enum Detail { FULL, MEDIUM, FAR }

    interface Change {
        void accept(int sectionX, int sectionY, int sectionZ);
    }

    private static final int FULL_RANGE = 48;
    private static final int MEDIUM_RANGE = 80;
    private static final int HYSTERESIS = 8;
    private static final int RADIUS = (MEDIUM_RANGE + HYSTERESIS + 15) / 16;
    private static final int WIDTH = RADIUS * 2 + 1;

    static final LodGrid EMPTY = new LodGrid();
    private final int x, y, z;
    private final int minX, minY, minZ;
    private final Detail[] cells;

    private LodGrid() {
        x = y = z = minX = minY = minZ = 0;
        cells = new Detail[0];
    }

    private LodGrid(int x, int y, int z, LodGrid previous) {
        this.x = x;
        this.y = y;
        this.z = z;
        minX = (x >> 4) - RADIUS;
        minY = (y >> 4) - RADIUS;
        minZ = (z >> 4) - RADIUS;
        cells = new Detail[WIDTH * WIDTH * WIDTH];
        int index = 0;
        for (int sy = minY; sy < minY + WIDTH; sy++) {
            for (int sz = minZ; sz < minZ + WIDTH; sz++) {
                for (int sx = minX; sx < minX + WIDTH; sx++) {
                    int dx = sx * 16 + 8 - x;
                    int dy = sy * 16 + 8 - y;
                    int dz = sz * 16 + 8 - z;
                    int distanceSq = dx * dx + dy * dy + dz * dz;
                    Detail old = previous.at(sx, sy, sz);
                    int full = FULL_RANGE + (old == Detail.FULL ? HYSTERESIS : 0);
                    int medium = MEDIUM_RANGE + (old != Detail.FAR ? HYSTERESIS : 0);
                    cells[index++] = distanceSq <= full * full ? Detail.FULL
                            : distanceSq <= medium * medium ? Detail.MEDIUM : Detail.FAR;
                }
            }
        }
    }

    LodGrid moveTo(int x, int y, int z) {
        long dx = x - this.x, dy = y - this.y, dz = z - this.z;
        if (this != EMPTY && dx * dx + dy * dy + dz * dz < 16) return this;
        return new LodGrid(x, y, z, this);
    }

    Detail at(int sx, int sy, int sz) {
        int a = sx - minX, b = sy - minY, c = sz - minZ;
        if (this == EMPTY || a < 0 || b < 0 || c < 0 || a >= WIDTH || b >= WIDTH || c >= WIDTH) {
            return Detail.FAR;
        }
        return cells[(b * WIDTH + c) * WIDTH + a];
    }

    // Visit each changed section once. The old window can be arbitrarily
    // far away after a teleport, so never iterate over the space between.
    void changesFrom(LodGrid previous, Change change) {
        if (this == previous) return;
        visit(previous, false, change);
        previous.visit(this, true, change);
    }

    private void visit(LodGrid other, boolean leaving, Change change) {
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] == Detail.FAR) continue;
            int sx = minX + i % WIDTH;
            int sy = minY + i / (WIDTH * WIDTH);
            int sz = minZ + i / WIDTH % WIDTH;
            Detail there = other.at(sx, sy, sz);
            if (leaving ? there == Detail.FAR : there != cells[i]) {
                change.accept(sx, sy, sz);
            }
        }
    }
}
