package net.minecraft.client.renderer.block.model;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

public record BakedQuad(int[] data, int tint, Direction side, TextureAtlasSprite sprite, boolean shade) {}
