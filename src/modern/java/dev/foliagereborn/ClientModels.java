package dev.foliagereborn;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.data.AtlasIds;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class ClientModels {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(FoliageReborn.ID);
    private record Entry(SprigMeshes meshes, Set<Block> overlap) {}
    private record Cache(TextureAtlasSprite marker, Map<Block, Entry> entries) {}
    private record Settings(FoliageConfig.Shape shape, Set<Block> enabled) {
        static Settings read() {
            var blocks = new HashSet<Block>();
            for (var species : SpeciesCatalog.BY_BLOCK.values()) {
                if (FoliageConfig.enabled(species)) blocks.add(species.block());
            }
            return new Settings(FoliageConfig.Shape.read(), Set.copyOf(blocks));
        }
    }
    private static volatile Cache cache;
    private static Settings applied;
    private static final Set<Block> SMALL = Set.of(Blocks.OAK_LEAVES, Blocks.BIRCH_LEAVES, Blocks.SPRUCE_LEAVES);
    // First used after the client config has loaded and block registration has completed.
    private static final class SpeciesCatalog {
        static final Map<Block, LeafSpecies> BY_BLOCK = discover();

        private static Map<Block, LeafSpecies> discover() {
            var species = new ArrayList<>(LeafSpecies.vanilla(true));
            OptionalLeaves.register(species);
            var byBlock = new LinkedHashMap<Block, LeafSpecies>();
            for (var leaf : species) byBlock.put(leaf.block(), leaf);
            return Collections.unmodifiableMap(byBlock);
        }
    }

    static boolean supports(BlockState state) {
        return enabled(state.getBlock());
    }

    private static boolean enabled(Block block) {
        if (!FoliageConfig.loaded()) return false;
        var species = SpeciesCatalog.BY_BLOCK.get(block);
        return species != null && FoliageConfig.enabled(species);
    }

    // The atlas itself can survive a resource reload, its missing sprite does not.
    private static synchronized Cache bake() {
        var atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        var marker = atlas.missingSprite();
        if (cache != null && cache.marker == marker) return cache;
        var entries = new IdentityHashMap<Block, Entry>();
        var sprites = new HashSet<TextureAtlasSprite>();
        var available = EnumSet.noneOf(SprigMeshes.Bop.class);
        applied = Settings.read();
        var shape = applied.shape();
        for (var s : SpeciesCatalog.BY_BLOCK.values()) {
            var outer = new ArrayList<TextureAtlasSprite>();
            outer.add(atlas.getSprite(s.spray()));
            for (var name : s.extras()) outer.add(atlas.getSprite(name));
            var branches = s.branches().stream().map(atlas::getSprite).toList();
            var crown = atlas.getSprite(s.crown());
            if (crown == marker || outer.contains(marker) || branches.contains(marker)) {
                LOG.warn("Missing foliage for {}, retaining original model", s.block());
                continue;
            }
            sprites.addAll(outer);
            sprites.addAll(branches);
            Set<Block> overlap = s.block() == Blocks.OAK_LEAVES ? Set.of(Blocks.OAK_LEAVES)
                    : SMALL.contains(s.block()) ? SMALL : SpeciesCatalog.BY_BLOCK.keySet();
            entries.put(s.block(), new Entry(new SprigMeshes(s.style(), crown, outer, branches, shape, s.bop()), overlap));
            if (s.bop() != null) available.add(s.bop());
        }
        WindShader.setSprites(sprites);
        if (!available.isEmpty() && !available.equals(FoliageConfig.availableBop)) {
            LOG.info("BOP foliage ready for {} leaf types: {}", available.size(), available);
        }
        FoliageConfig.availableBop = Set.copyOf(available);
        return cache = new Cache(marker, Map.copyOf(entries));
    }

    static List<LeafQuad> geometry(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        if (!supports(state)) return null;
        var current = cache;
        if (current == null || current.marker != Minecraft.getInstance().getAtlasManager()
                .getAtlasOrThrow(AtlasIds.BLOCKS).missingSprite()) current = bake();
        var e = current.entries.get(state.getBlock());
        return e == null ? null : LeafGeometry.build(level, pos, state, e.meshes, e.overlap, ClientModels::enabled);
    }

    static void updateShape() {
        synchronized (ClientModels.class) {
            var update = Settings.read();
            if (update.equals(applied)) {
                if (!FoliageConfig.RAIN.get()) RainDrips.clear();
                return;
            }
            applied = update;
            cache = null;
        }
        RainDrips.clear();
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || mc.getCameraEntity() == null) return;
        var center = mc.getCameraEntity().blockPosition();
        int x = center.getX() >> 4, z = center.getZ() >> 4;
        int radius = mc.options.getEffectiveRenderDistance() + 1;
        level.setSectionRangeDirty(x - radius, level.getMinSectionY(), z - radius,
                x + radius, level.getMaxSectionY(), z + radius);
    }

    public static void tick(Minecraft mc) {
        if (!FoliageConfig.loaded()) return;
        if (cache == null && FoliageConfig.BOP != null && mc.getOverlay() == null) bake();
        FoliageScreen.tickReload();
        if (FoliageScreen.OPEN.consumeClick() && mc.screen == null && mc.level != null) {
            mc.setScreen(new FoliageScreen(null));
        }
        ClientLod.tick();
        ClientContacts.tick();
        RainDrips.tick();
    }

    static int color(int abgr, int tint) {
        int r = (abgr & 255) * (tint >> 16 & 255) / 255;
        int g = (abgr >> 8 & 255) * (tint >> 8 & 255) / 255;
        int b = (abgr >> 16 & 255) * (tint & 255) / 255;
        return 0xff000000 | r << 16 | g << 8 | b;
    }
}
