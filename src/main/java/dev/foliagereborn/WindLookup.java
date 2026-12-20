package dev.foliagereborn;

import java.util.List;

/** Two texel rectangles per ivec4. Grow the cell size on reload, keeping the GPU budget fixed. */
record WindLookup(int tile, int probes, int[] bounds) {
    static final int CAPACITY = 256;

    record Rect(int x, int y, int right, int bottom) {}

    static WindLookup build(List<Rect> sprites) {
        if (sprites.isEmpty() || sprites.size() > CAPACITY) return null;
        for (var r : sprites) {
            if (r.x < 0 || r.y < 0 || r.right <= r.x || r.bottom <= r.y
                    || r.right > 65535 || r.bottom > 65535) return null;
        }
        // Index the whole rectangle. A higher-resolution replacement can span
        // several rows, and inverted UVs can put the flexible edge on either wing.
        int target = Math.max(sprites.size(), CAPACITY * 3 / 4);
        for (int tile = 64; tile <= 65536; tile *= 2) {
            long entries = 0;
            for (var r : sprites) {
                entries += (long) ((r.right - 1) / tile - r.x / tile + 1)
                        * ((r.bottom - 1) / tile - r.y / tile + 1);
            }
            if (entries <= target) return index(sprites, tile);
        }
        return null;
    }

    private static WindLookup index(List<Rect> sprites, int tile) {
        int[] bounds = new int[CAPACITY * 2];
        int probes = 0;
        for (var r : sprites) {
            for (int y = r.y / tile; y <= (r.bottom - 1) / tile; y++) {
                for (int x = r.x / tile; x <= (r.right - 1) / tile; x++) {
                    int slot = (x + 31 * y) & (CAPACITY - 1);
                    int steps = 1;
                    while (bounds[2 * slot + 1] != 0) {
                        slot = (slot + 1) & (CAPACITY - 1);
                        steps++;
                    }
                    bounds[2 * slot] = r.x | (r.y << 16);
                    bounds[2 * slot + 1] = r.right | (r.bottom << 16);
                    probes = Math.max(probes, steps);
                }
            }
        }
        return new WindLookup(tile, probes, bounds);
    }
}
