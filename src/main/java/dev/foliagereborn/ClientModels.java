package dev.foliagereborn;

import java.util.IdentityHashMap;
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
    private record Species(Block block, SprigMeshes.Style style, ResourceLocation spray, ResourceLocation crown) {
        Species(Block block, SprigMeshes.Style style, String prefix) {
            this(block, style, model(prefix + "leaf"), model(prefix + "crown"));
        }

        private static ResourceLocation model(String name) {
            return Objects.requireNonNull(ResourceLocation.tryBuild(FoliageReborn.ID, "block/" + name));
        }
    }

    private static final Species[] SPECIES = {
            new Species(Blocks.OAK_LEAVES, SprigMeshes.Style.OAK, ""),
            new Species(Blocks.BIRCH_LEAVES, SprigMeshes.Style.BIRCH, "birch_"),
            new Species(Blocks.SPRUCE_LEAVES, SprigMeshes.Style.SPRUCE, "spruce_")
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
        }
    }

    @SubscribeEvent
    public static void wrapLeaves(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        var active = new IdentityHashMap<Block, SprigMeshes>();
        for (var species : SPECIES) {
            var spray = sprite(models.get(species.spray()));
            var crown = sprite(models.get(species.crown()));
            if (spray == null || crown == null) {
                LOG.warn("Foliage Reborn sprites unavailable for {}, retaining original models", species.block());
                continue;
            }
            active.put(species.block(), new SprigMeshes(species.style(), spray, crown));
        }
        // Retain Oak's original bounds. New species can reach across a mixed
        // seam, but only into leaves with textures available on this reload.
        var supported = Set.copyOf(active.keySet());
        active.forEach((block, meshes) -> wrap(models, block, meshes,
                block == Blocks.OAK_LEAVES ? Set.of(block) : supported));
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
        LOG.info("Foliage Reborn wrapped {} {} states with {} variants per panel",
                count, block, SprigMeshes.VARIANTS);
    }
}
