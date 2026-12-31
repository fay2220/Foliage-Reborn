package dev.foliagereborn;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

record LeafQuad(int[] getVertices, int tint, TextureAtlasSprite getSprite) {}

public final class QuadLayout {
    static final int STRIDE = 8, POSITION = 0, COLOR = 3, UV0 = 4, NORMAL = 7;

    static boolean transparent(SpriteContents sprite, int x, int y) {
        return sprite.isTransparent(0, x, y);
    }

    static LeafQuad create(int[] v, int tint, Direction face, TextureAtlasSprite sprite, boolean shade) {
        return new LeafQuad(v, tint, sprite);
    }

    public static boolean render(BlockAndTintGetter level, BlockPos pos, BlockState state,
                                 PoseStack stack, VertexConsumer out, int overlay) {
        var quads = ClientModels.geometry(level, pos, state);
        if (quads == null) return false;
        var pose = stack.last();
        int light = LevelRenderer.getLightColor(level, pos);
        int tint = Minecraft.getInstance().getBlockColors().getColor(state, level, pos, 0);
        for (var q : quads) {
            int[] v = q.getVertices();
            for (int i = 0; i < v.length; i += STRIDE) {
                int normal = v[i + NORMAL];
                out.addVertex(pose, Float.intBitsToFloat(v[i]), Float.intBitsToFloat(v[i+1]), Float.intBitsToFloat(v[i+2]))
                        .setColor(ClientModels.color(v[i+COLOR], q.tint() < 0 ? -1 : tint))
                        .setUv(Float.intBitsToFloat(v[i+UV0]), Float.intBitsToFloat(v[i+UV0+1]))
                        .setOverlay(overlay).setLight(light)
                        .setNormal(pose, (byte)normal / 127f, (byte)(normal >> 8) / 127f, (byte)(normal >> 16) / 127f);
            }
        }
        return true;
    }
}
