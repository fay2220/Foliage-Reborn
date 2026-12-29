package dev.foliagereborn;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.LeavesBlock;
import org.slf4j.LoggerFactory;

/** Explicit opt-ins only. No third-party classes or registry lookups during static initialization. */
final class OptionalLeaves {
    static void register(List<LeafSpecies> entries) {
        for (var tree : FoliageConfig.BOP_LEAVES.keySet()) {
            var block = findLeaf(tree.key + "_leaves");
            if (block == null && tree == SprigMeshes.Bop.ORIGIN) {
                block = findLeaf("origin_oak_leaves");
            }
            if (block == null) {
                LoggerFactory.getLogger(FoliageReborn.ID).info("Skipping unavailable BOP leaf {}", tree.key);
                continue;
            }
            entries.add(new LeafSpecies(block, tree));
        }
    }

    private static LeavesBlock findLeaf(String name) {
        var registry = BuiltInRegistries.BLOCK;
        var id = ResourceLocation.tryBuild("biomesoplenty", name);
        var block = registry.getOptional(id).orElse(null);
        // Reject default values and IDs reused for unrelated blocks.
        return block instanceof LeavesBlock leaf && id.equals(registry.getKey(leaf)) ? leaf : null;
    }

    private OptionalLeaves() {}
}
