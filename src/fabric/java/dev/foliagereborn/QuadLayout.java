package dev.foliagereborn;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

final class QuadLayout {
    static final int STRIDE = 8;
    static final int POSITION = 0;
    static final int COLOR = 3;
    static final int UV0 = 4;
    static final int NORMAL = 7;

    static boolean transparent(net.minecraft.client.renderer.texture.SpriteContents sprite, int x, int y) {
        return sprite.isTransparent(0, x, y);
    }

    static BakedQuad create(int[] vertices, int tint, Direction face, TextureAtlasSprite sprite, boolean shade) {
        return new BakedQuad(vertices, tint, face, sprite, shade);
    }
}
