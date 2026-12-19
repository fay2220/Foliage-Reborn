package dev.foliagereborn;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraftforge.client.model.IQuadTransformer;

final class QuadLayout {
    static final int STRIDE = IQuadTransformer.STRIDE;
    static final int POSITION = IQuadTransformer.POSITION;
    static final int COLOR = IQuadTransformer.COLOR;
    static final int UV0 = IQuadTransformer.UV0;
    static final int NORMAL = IQuadTransformer.NORMAL;

    static boolean transparent(net.minecraft.client.renderer.texture.SpriteContents sprite, int x, int y) {
        return (sprite.getOriginalImage().getPixelRGBA(x, y) >>> 24) < 128;
    }

    static BakedQuad create(int[] vertices, int tint, Direction face, TextureAtlasSprite sprite, boolean shade) {
        return new BakedQuad(vertices, tint, face, sprite, shade, false);
    }
}
