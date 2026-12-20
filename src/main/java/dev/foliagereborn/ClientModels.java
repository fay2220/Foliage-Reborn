package dev.foliagereborn;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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

    private static volatile List<MeshSource> sources = List.of();
    private static volatile Set<Block> disabled = Set.of();

    private static Set<Block> disabledLeaves() {
        var result = new HashSet<Block>();
        for (var species : SPECIES) {
            if (!FoliageConfig.LEAVES.get(species.style()).get()) result.add(species.block());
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
        for (var source : sources) {
            var replacement = source.meshes.withShape(shape);
            if (replacement != source.meshes) {
                source.meshes = replacement;
                changed = true;
            }
        }
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (changed && mc.level != null) mc.levelRenderer.allChanged();
    }

    // Keep Oak's existing resource names so texture overrides still resolve.
    private record Species(Block block, SprigMeshes.Style style, ResourceLocation spray, ResourceLocation crown,
                           List<ResourceLocation> extras) {
        Species(Block block, SprigMeshes.Style style, String prefix) {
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
    }

    private static final Species[] SPECIES = {
            new Species(Blocks.OAK_LEAVES, SprigMeshes.Style.OAK, ""),
            new Species(Blocks.BIRCH_LEAVES, SprigMeshes.Style.BIRCH, "birch_"),
            new Species(Blocks.SPRUCE_LEAVES, SprigMeshes.Style.SPRUCE, "spruce_"),
            new Species(Blocks.JUNGLE_LEAVES, SprigMeshes.Style.JUNGLE, "jungle_"),
            new Species(Blocks.ACACIA_LEAVES, SprigMeshes.Style.ACACIA, "acacia_"),
            new Species(Blocks.DARK_OAK_LEAVES, SprigMeshes.Style.DARK_OAK, "dark_oak_"),
            new Species(Blocks.MANGROVE_LEAVES, SprigMeshes.Style.MANGROVE, "mangrove_"),
            new Species(Blocks.CHERRY_LEAVES, SprigMeshes.Style.CHERRY, "cherry_"),
            new Species(Blocks.AZALEA_LEAVES, SprigMeshes.Style.AZALEA, "azalea_"),
            new Species(Blocks.FLOWERING_AZALEA_LEAVES, SprigMeshes.Style.FLOWERING_AZALEA, "flowering_azalea_")
    };

    static boolean supports(BlockState state) {
        for (var species : SPECIES) {
            if (state.is(species.block())) return enabled(species.block());
        }
        return false;
    }

    @SubscribeEvent
    public static void registerSprites(ModelEvent.RegisterAdditional event) {
        for (var species : SPECIES) {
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
        for (var species : SPECIES) {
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
            active.put(species.block(), new MeshSource(new SprigMeshes(species.style(), crown, outer, branches, FoliageConfig.Shape.read())));
            sprays.addAll(branches);
            sprays.addAll(outer);
        }
        // Exclude the crown sprites used at the bark, under snow and on spruce drapes.
        WindShader.setSprites(sprays);
        sources = List.copyOf(active.values());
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
