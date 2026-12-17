package dev.foliagereborn;

import java.util.HashMap;
import java.util.Map;

import static dev.foliagereborn.LodGrid.Detail.*;

/** Regression checks for the section grid, run without starting a game or loading Forge. */
public final class LodChecks {
    private record Cell(int x, int y, int z) {}

    public static void main(String[] args) {
        var view = LodGrid.EMPTY.moveTo(8, 8, 8);
        require(view.at(0, 0, 0) == FULL);
        require(view.at(-3, 0, 0) == FULL);
        require(view.at(0, -4, 0) == MEDIUM);
        require(view.at(0, 0, -5) == MEDIUM);
        require(view.at(0, 6, 0) == FAR);
        require(view.moveTo(10, 10, 10) == view);

        // Cross each threshold from both directions, including a reversal in each band.
        int[] distances = {48, 52, 56, 60, 52, 48, 80, 88, 92, 84, 80, 40};
        var expected = new LodGrid.Detail[]{FULL, FULL, FULL, MEDIUM, MEDIUM, FULL,
                MEDIUM, MEDIUM, FAR, FAR, MEDIUM, FULL};
        for (int i = 0; i < distances.length; i++) {
            view = view.moveTo(8 + distances[i], 8, 8);
            require(view.at(0, 0, 0) == expected[i]);
        }

        // Simulate an active renderer with a map of the currently non-far sections.
        var active = new HashMap<Cell, LodGrid.Detail>();
        view = LodGrid.EMPTY;
        for (int step = -64; step <= 64; step++) {
            view = verifyChanges(view, active, step * 3, -49 + step, -step * 2);
        }
        view = verifyChanges(view, active, -29_999_900, -60, 29_999_900);
        view = verifyChanges(view, active, 29_999_900, 318, -29_999_900);
        verifyChanges(view, active, 0, 0, 0);
    }

    private static LodGrid verifyChanges(LodGrid old, Map<Cell, LodGrid.Detail> active, int x, int y, int z) {
        var next = old.moveTo(x, y, z);
        next.changesFrom(old, (sx, sy, sz) -> {
            var cell = new Cell(sx, sy, sz);
            var before = old.at(sx, sy, sz);
            var after = next.at(sx, sy, sz);
            require(before != after && before == active.getOrDefault(cell, FAR));
            if (after == FAR) active.remove(cell);
            else active.put(cell, after);
        });
        int count = 0;
        for (int sy = (y >> 4) - 7; sy <= (y >> 4) + 7; sy++) {
            for (int sz = (z >> 4) - 7; sz <= (z >> 4) + 7; sz++) {
                for (int sx = (x >> 4) - 7; sx <= (x >> 4) + 7; sx++) {
                    var tier = next.at(sx, sy, sz);
                    if (tier != FAR) {
                        require(active.get(new Cell(sx, sy, sz)) == tier);
                        count++;
                    }
                }
            }
        }
        require(count == active.size());
        return next;
    }

    private static void require(boolean valid) {
        if (!valid) throw new AssertionError("Unexpected foliage LOD or section transition");
    }
}
