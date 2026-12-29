package dev.foliagereborn;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(FoliageReborn.ID)
public final class FoliageReborn {
    public static final String ID = "foliagereborn";

    static boolean hasBop() {
        return net.minecraftforge.fml.ModList.get().getModFileById("biomesoplenty") != null;
    }

    public FoliageReborn(FMLJavaModLoadingContext context) {
        if (FMLEnvironment.dist.isClient()) {
            var bus = context.getModBusGroup();
            ModConfigEvent.Loading.getBus(bus).addListener(FoliageScreen::configLoaded);
            ModConfigEvent.Reloading.getBus(bus).addListener(FoliageScreen::reloaded);
            RegisterKeyMappingsEvent.BUS.addListener(FoliageScreen::registerKeys);
            context.registerConfig(ModConfig.Type.CLIENT, FoliageConfig.SPEC);
            context.registerExtensionPoint(ConfigScreenFactory.class,
                    () -> new ConfigScreenFactory(FoliageScreen::new));
        }
    }
}
