package dev.foliagereborn;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

@Mod(FoliageReborn.ID)
public final class FoliageReborn {
    public static final String ID = "foliagereborn";

    public FoliageReborn() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, FoliageConfig.SPEC);
    }
}
