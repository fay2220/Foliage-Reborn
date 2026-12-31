package dev.foliagereborn;

import java.util.ArrayList;
import static dev.foliagereborn.WindLookup.Rect;

final class WindChecks {
    // Simulate the integer lookup in frFlex, including collisions, tile edges and packed high bits.
    private static Rect find(WindLookup table, int x, int y) {
        int start = x / table.tile() + 31 * (y / table.tile());
        for (int i = 0; i < table.probes(); i++) {
            int index = 2 * ((start + i) & (WindLookup.CAPACITY - 1));
            int a = table.bounds()[index], b = table.bounds()[index + 1];
            if (b == 0) break;
            var rect = new Rect(a & 65535, a >>> 16, b & 65535, b >>> 16);
            if (rect.x() <= x && rect.y() <= y && x < rect.right() && y < rect.bottom()) return rect;
        }
        return null;
    }

    static void run() {
        for (int size : new int[]{64, 128, 256, 512}) {
            var sprites = new ArrayList<Rect>();
            int all = 74 + 7 * SprigMeshes.Bop.values().length;
            for (int i = 0; i < all; i++) {
                int x = (i % 16) * size + 17, y = (i / 16) * size + 33000;
                sprites.add(new Rect(x, y, x + size, y + size));
                if (sprites.size() != 74 && sprites.size() != 123 && sprites.size() != 172
                        && sprites.size() != 180 && sprites.size() != all) continue;
                var table = WindLookup.build(sprites);
                if (table == null || find(table, 16, 33001) != null) throw new AssertionError(size);
                for (var r : sprites) {
                    for (int dx : new int[]{0, size / 2, size - 1}) {
                        for (int dy : new int[]{0, size / 2, size - 1}) {
                            if (!r.equals(find(table, r.x() + dx, r.y() + dy))) throw new AssertionError(r);
                        }
                    }
                }
            }
        }
        var full = new ArrayList<Rect>();
        for (int x = 0; x <= WindLookup.CAPACITY; x++) full.add(new Rect(x, 0, x + 1, 1));
        if (WindLookup.build(full) != null) throw new AssertionError("overflow must be reported");
    }
}
