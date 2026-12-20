package dev.foliagereborn;

import java.util.List;

/** Explicit opt-ins only. No third-party classes or registry lookups during static initialization. */
final class OptionalLeaves {
    static void register(List<LeafSpecies> entries) {
        // Add verified block IDs here with LeafSpecies.addOptional(entries, id, style).
    }

    private OptionalLeaves() {}
}
