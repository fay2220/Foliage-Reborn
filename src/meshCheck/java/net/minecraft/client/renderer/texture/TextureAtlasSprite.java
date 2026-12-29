package net.minecraft.client.renderer.texture;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

public record TextureAtlasSprite(String name, BufferedImage image) {
    public static TextureAtlasSprite load(String name) throws IOException {
        File root = new File(name.startsWith("bop/") ? "src/bop/resources/assets/foliagereborn"
                : "src/main/resources/assets/foliagereborn");
        if (!new File(root, "models/block/" + name + ".json").isFile()) throw new IOException(name);
        var image = ImageIO.read(new File(root, "textures/block/" + name + ".png"));
        if (image.getWidth() != 64 || image.getHeight() != 64) throw new IOException(name);
        return new TextureAtlasSprite(name, image);
    }

    public TextureAtlasSprite contents() { return this; }
    public int width() { return image.getWidth(); }
    public int height() { return image.getHeight(); }
    public float getU0() { return 0; }
    public float getV0() { return 0; }
    public float getU1() { return 1; }
    public float getV1() { return 1; }
}
