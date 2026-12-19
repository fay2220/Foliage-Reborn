package dev.foliagereborn.mixin;

import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.BuiltInPackSource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BuiltInPackSource.class)
abstract class ResourcesMixin {
    // Bare Loader does not expose mod assets. Let Fabric API handle them when installed.
    @Inject(method = {"loadPacks", "method_14453"}, at = @At("RETURN"), remap = false)
    private void foliageReborn$assets(Consumer<Pack> output, CallbackInfo ci) {
        var loader = FabricLoader.getInstance();
        if (!((Object) this instanceof ClientPackSource) || loader.isModLoaded("fabric-resource-loader-v0")) return;
        var root = loader.getModContainer("foliagereborn").orElseThrow().findPath("assets").orElseThrow().getParent();
        var pack = Pack.readMetaAndCreate("foliagereborn", Component.literal("Foliage Reborn"), true,
                id -> new PathPackResources(id, root, true), PackType.CLIENT_RESOURCES,
                Pack.Position.BOTTOM, PackSource.BUILT_IN);
        if (pack != null) output.accept(pack);
    }
}
