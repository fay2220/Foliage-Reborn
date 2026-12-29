package dev.foliagereborn;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod.EventBusSubscriber(modid = FoliageReborn.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModels {
    private static final Logger LOG = LoggerFactory.getLogger(FoliageReborn.ID);

    private static volatile Map<Block, MeshSource> sources = Map.of();
    private static volatile Set<Block> disabled = Set.of();

    private static Set<Block> disabledLeaves() {
        var result = new HashSet<Block>();
        for (var species : entries) {
            if (!FoliageConfig.enabled(species)) result.add(species.block());
        }
        return Set.copyOf(result);
    }

    static boolean enabled(Block block) {
        return !disabled.contains(block);
    }

    // Chunk workers finish with the old cache while new blocks get the new shape.
    static final class MeshSource {
        volatile SprigMeshes meshes;

        MeshSource(SprigMeshes meshes) {
            this.meshes = meshes;
        }
    }

    static void updateShape() {
        var shape = FoliageConfig.Shape.read();
        var next = disabledLeaves();
        boolean changed = !next.equals(disabled);
        disabled = next;
        if (changed || !FoliageConfig.RAIN.get()) RainDrips.clear();
        for (var source : Set.copyOf(sources.values())) {
            var replacement = source.meshes.withShape(shape);
            if (replacement != source.meshes) {
                source.meshes = replacement;
                changed = true;
            }
        }
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (changed && mc.level != null) mc.levelRenderer.allChanged();
    }

    private static volatile List<LeafSpecies> entries = LeafSpecies.vanilla(true);

    static boolean supports(BlockState state) {
        return sources.containsKey(state.getBlock()) && enabled(state.getBlock());
    }

    @SubscribeEvent
    public static void registerSprites(ModelEvent.RegisterAdditional event) {
        var registered = new ArrayList<>(LeafSpecies.vanilla(true));
        OptionalLeaves.register(registered);
        entries = List.copyOf(registered);
        for (var species : entries) {
            event.register(ClientPlatform.model(species.spray()));
            event.register(ClientPlatform.model(species.crown()));
            species.extras().forEach(id -> event.register(ClientPlatform.model(id)));
            species.branches().forEach(id -> event.register(ClientPlatform.model(id)));
        }
    }

    @SubscribeEvent
    public static void wrapLeaves(ModelEvent.ModifyBakingResult event) {
        disabled = disabledLeaves();
        var models = event.getModels();
        var active = new IdentityHashMap<Block, MeshSource>();
        var sprays = new HashSet<TextureAtlasSprite>();
        var available = java.util.EnumSet.noneOf(SprigMeshes.Bop.class);
        for (var species : entries) {
            var spray = sprite(models.get(ClientPlatform.model(species.spray())));
            var crown = sprite(models.get(ClientPlatform.model(species.crown())));
            if (spray == null || crown == null) {
                LOG.warn("Foliage Reborn sprites unavailable for {}, retaining original models", species.block());
                continue;
            }
            var outer = new ArrayList<TextureAtlasSprite>();
            outer.add(spray);
            for (var id : species.extras()) {
                var extra = sprite(models.get(ClientPlatform.model(id)));
                if (extra != null && !outer.contains(extra)) outer.add(extra);
            }
            var branches = new ArrayList<TextureAtlasSprite>();
            for (var id : species.branches()) {
                var branch = sprite(models.get(ClientPlatform.model(id)));
                if (branch != null) branches.add(branch);
            }
            if (species.bop() != null) {
                // Colored and biome-tinted slots must stay in their authored order.
                if (outer.size() != 4 || branches.size() != 3) {
                    LOG.warn("Incomplete BOP sprites for {}, retaining original models", species.block());
                    continue;
                }
                available.add(species.bop());
            }
            var source = new MeshSource(new SprigMeshes(species.style(), crown, outer, branches,
                    FoliageConfig.Shape.read(), species.bop()));
            active.put(species.block(), source);
            sprays.addAll(branches);
            sprays.addAll(outer);
        }
        // Exclude the crown sprites used at the bark, under snow and on spruce drapes.
        WindShader.setSprites(sprays);
        sources = Map.copyOf(active);
        FoliageConfig.availableBop = Set.copyOf(available);
        // Keep v0.7.1 wall masks for existing leaves, even in mixed builds.
        // Let the new foliage reach across the seam from its own side.
        var supported = Set.copyOf(active.keySet());
        var original = new HashSet<>(Set.of(Blocks.OAK_LEAVES, Blocks.BIRCH_LEAVES, Blocks.SPRUCE_LEAVES));
        original.retainAll(supported);
        var previous = Set.copyOf(original);
        active.forEach((block, meshes) -> {
            var overlap = previous.contains(block) ? previous : supported;
            wrap(models, block, meshes, block == Blocks.OAK_LEAVES ? Set.of(block) : overlap);
        });
    }

    private static TextureAtlasSprite sprite(BakedModel model) {
        if (model == null) return null;
        var sprite = model.getParticleIcon(ModelData.EMPTY);
        return sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation()) ? null : sprite;
    }

    private static void wrap(Map<? super ModelResourceLocation, BakedModel> models, Block block, MeshSource meshes,
                             Set<Block> overlap) {
        // A pack may share a single baked model between different blocks.
        Map<BakedModel, LeafModel> wrapped = new IdentityHashMap<>();
        int count = 0;
        for (var state : block.getStateDefinition().getPossibleStates()) {
            var key = BlockModelShaper.stateToModelLocation(state);
            var original = models.get(key);
            if (original != null) {
                models.put(key, wrapped.computeIfAbsent(original, model -> new LeafModel(model, block, meshes, overlap)));
                count++;
            }
        }
        LOG.info("Foliage Reborn wrapped {} {} states with {} corner profiles",
                count, block, SprigMeshes.CORNER_PROFILES);
    }
}
