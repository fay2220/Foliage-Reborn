package dev.foliagereborn;

import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

record LeafQuad(int[] getVertices, int tint, TextureAtlasSprite getSprite, BakedQuad baked) {}

public final class QuadLayout {
    static final int STRIDE = 8, POSITION = 0, COLOR = 3, UV0 = 4, NORMAL = 7;

    static boolean transparent(SpriteContents sprite, int x, int y) {
        return sprite.isTransparent(0, x, y);
    }

    private static Vector3f point(int[] v, int i) {
        return new Vector3f(Float.intBitsToFloat(v[i]), Float.intBitsToFloat(v[i+1]), Float.intBitsToFloat(v[i+2]));
    }

    private static long uv(int[] v, int i) {
        return UVPair.pack(Float.intBitsToFloat(v[i+4]), Float.intBitsToFloat(v[i+5]));
    }

    static LeafQuad create(int[] v, int tint, Direction face, TextureAtlasSprite sprite, boolean shade) {
        var moving = RenderTypes.cutoutMovingBlock();
        var material = new BakedQuad.MaterialInfo(sprite, ChunkSectionLayer.CUTOUT, moving, tint, shade, 0);
        var baked = new BakedQuad(point(v, 0), point(v, 8), point(v, 16), point(v, 24),
                uv(v, 0), uv(v, 8), uv(v, 16), uv(v, 24), face, material);
        return new LeafQuad(v, tint, sprite, baked);
    }

    public static boolean render(BlockQuadOutput out, float x, float y, float z, BlockAndTintGetter level,
                                 BlockPos pos, BlockState state) {
        var quads = ClientModels.geometry(level, pos, state);
        if (quads == null) return false;
        var instance = new QuadInstance();
        instance.setLightCoords(LightCoordsUtil.getLightCoords(level, pos));
        var source = Minecraft.getInstance().getBlockColors().getTintSource(state, 0);
        int tint = source == null ? -1 : source.colorInWorld(state, level, pos);
        for (var q : quads) {
            for (int i = 0; i < 4; i++) {
                instance.setColor(i, ClientModels.color(q.getVertices()[i * STRIDE + COLOR], q.tint() < 0 ? -1 : tint));
            }
            out.put(x, y, z, q.baked(), instance);
        }
        return true;
    }
}
