package dev.foliagereborn;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

// Keep Oak's existing resource names so texture overrides still resolve.
record LeafSpecies(Block block, SprigMeshes.Style style, ResourceLocation spray, ResourceLocation crown,
                       List<ResourceLocation> extras) {
    LeafSpecies(Block block, SprigMeshes.Style style, String prefix) {
        this(block, style, model(prefix + "leaf"), model(prefix + "crown"),
                extras(prefix.isEmpty() ? "oak_" : prefix));
    }

    private static List<ResourceLocation> extras(String prefix) {
        var names = new ArrayList<ResourceLocation>();
        if (prefix.equals("oak_")) names.add(model("oak_twig"));
        for (String shape : List.of("fork", "fan", "spire")) names.add(model(prefix + shape));
        if (prefix.equals("cherry_")) {
            for (String shape : List.of("bough", "arch", "twig")) names.add(model(prefix + shape));
        }
        return List.copyOf(names);
    }

    private static ResourceLocation model(String name) {
        return Objects.requireNonNull(ResourceLocation.tryBuild(FoliageReborn.ID, "block/" + name));
    }

    List<ResourceLocation> branches() {
        String prefix = style.name().toLowerCase(java.util.Locale.ROOT) + "_branch_";
        return List.of(model(prefix + "80"), model(prefix + "50"), model(prefix + "20"));
    }

    static List<LeafSpecies> vanilla(boolean azaleas) {
        var result = new ArrayList<>(List.of(
                new LeafSpecies(Blocks.OAK_LEAVES, SprigMeshes.Style.OAK, ""),
                new LeafSpecies(Blocks.BIRCH_LEAVES, SprigMeshes.Style.BIRCH, "birch_"),
                new LeafSpecies(Blocks.SPRUCE_LEAVES, SprigMeshes.Style.SPRUCE, "spruce_"),
                new LeafSpecies(Blocks.JUNGLE_LEAVES, SprigMeshes.Style.JUNGLE, "jungle_"),
                new LeafSpecies(Blocks.ACACIA_LEAVES, SprigMeshes.Style.ACACIA, "acacia_"),
                new LeafSpecies(Blocks.DARK_OAK_LEAVES, SprigMeshes.Style.DARK_OAK, "dark_oak_"),
                new LeafSpecies(Blocks.MANGROVE_LEAVES, SprigMeshes.Style.MANGROVE, "mangrove_"),
                new LeafSpecies(Blocks.CHERRY_LEAVES, SprigMeshes.Style.CHERRY, "cherry_")));
        if (azaleas) {
            result.add(new LeafSpecies(Blocks.AZALEA_LEAVES, SprigMeshes.Style.AZALEA, "azalea_"));
            result.add(new LeafSpecies(Blocks.FLOWERING_AZALEA_LEAVES, SprigMeshes.Style.FLOWERING_AZALEA, "flowering_azalea_"));
        }
        return List.copyOf(result);
    }

    // Resolve after block registration. An alias shares its template's assets, switch and mesh cache.
    static void addOptional(List<LeafSpecies> entries, ResourceLocation id, SprigMeshes.Style style) {
        BuiltInRegistries.BLOCK.getOptional(id).ifPresent(block -> {
            if (entries.stream().anyMatch(entry -> entry.block == block)) return;
            var template = entries.stream().filter(entry -> entry.style == style).findFirst().orElseThrow();
            entries.add(new LeafSpecies(block, style, template.spray, template.crown, template.extras));
        });
    }
}
