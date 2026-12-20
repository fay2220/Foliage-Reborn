package dev.foliagereborn;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

final class QuadLayout {
    static final int STRIDE = 8, POSITION = 0, COLOR = 3, UV0 = 4, NORMAL = 7;

    static boolean transparent(TextureAtlasSprite sprite, int x, int y) {
        return (sprite.image().getRGB(x, y) >>> 24) < 128;
    }

    static BakedQuad create(int[] vertices, int tint, Direction face, TextureAtlasSprite sprite, boolean shade) {
        return new BakedQuad(vertices, tint, face, sprite, shade);
    }
}
