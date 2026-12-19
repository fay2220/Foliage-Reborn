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
            return List.copyOf(names);
        }

        private static ResourceLocation model(String name) {
            return Objects.requireNonNull(ResourceLocation.tryBuild(FoliageReborn.ID, "block/" + name));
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
            new Species(Blocks.CHERRY_LEAVES, SprigMeshes.Style.CHERRY, "cherry_")
    };

    static boolean supports(BlockState state) {
        for (var species : SPECIES) {
            if (state.is(species.block())) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void registerSprites(ModelEvent.RegisterAdditional event) {
        for (var species : SPECIES) {
            event.register(species.spray());
            event.register(species.crown());
            species.extras().forEach(event::register);
        }
    }

    @SubscribeEvent
    public static void wrapLeaves(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        var active = new IdentityHashMap<Block, SprigMeshes>();
        var sprays = new HashSet<TextureAtlasSprite>();
        for (var species : SPECIES) {
            var spray = sprite(models.get(species.spray()));
            var crown = sprite(models.get(species.crown()));
            if (spray == null || crown == null) {
                LOG.warn("Foliage Reborn sprites unavailable for {}, retaining original models", species.block());
                continue;
            }
            var outer = new ArrayList<TextureAtlasSprite>();
            outer.add(spray);
            for (var id : species.extras()) {
                var extra = sprite(models.get(id));
                if (extra != null && !outer.contains(extra)) outer.add(extra);
            }
            active.put(species.block(), new SprigMeshes(species.style(), crown, outer));
            sprays.addAll(outer);
        }
        // Exclude the crown sprites used at the bark, under snow and on spruce drapes.
        WindShader.setSprites(sprays);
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

    private static void wrap(Map<ResourceLocation, BakedModel> models, Block block, SprigMeshes meshes,
                             Set<Block> overlap) {
        // A pack may share a single baked model between different blocks.
        Map<BakedModel, LeafModel> wrapped = new IdentityHashMap<>();
        int count = 0;
        for (var state : block.getStateDefinition().getPossibleStates()) {
            var key = BlockModelShaper.stateToModelLocation(state);
            var original = models.get(key);
            if (original != null) {
                models.put(key, wrapped.computeIfAbsent(original, model -> new LeafModel(model, meshes, overlap)));
                count++;
            }
        }
        LOG.info("Foliage Reborn wrapped {} {} states with {} corner profiles",
                count, block, SprigMeshes.CORNER_PROFILES);
    }
}
