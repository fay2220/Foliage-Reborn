package dev.foliagereborn;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

@Mod(FoliageReborn.ID)
public final class FoliageReborn {
    public static final String ID = "foliagereborn";

    static boolean hasBop() {
        return ClientPlatform.BOP && net.minecraftforge.fml.ModList.get().isLoaded("biomesoplenty");
    }

    public FoliageReborn() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, FoliageConfig.SPEC);
    }
}
