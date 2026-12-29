"""Generate NeoForge 1.21.1 adapters from the shared Forge sources."""
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

def prepare(destination):
    for folder in ("src/main/java", "src/mc1.21.1/java"):
        for file in (ROOT / folder).rglob("*.java"):
            text = file.read_text(encoding="utf-8")
            text = (text.replace("net.minecraftforge.api.", "net.neoforged.api.")
                    .replace("net.minecraftforge.eventbus.", "net.neoforged.bus.")
                    .replace("net.minecraftforge.fml.", "net.neoforged.fml.")
                    .replace("net.minecraftforge.client.", "net.neoforged.neoforge.client.")
                    .replace("net.minecraftforge.common.", "net.neoforged.neoforge.common.")
                    .replace("net.minecraftforge.event.", "net.neoforged.neoforge.event.")
                    .replace("ForgeConfigSpec", "ModConfigSpec")
                    .replace("ForgeSlider", "ExtendedSlider")
                    .replace("import net.neoforged.fml.common.Mod;",
                             "import net.neoforged.fml.common.Mod;\nimport net.neoforged.fml.common.EventBusSubscriber;")
                    .replace("Mod.EventBusSubscriber", "EventBusSubscriber"))
            if file.name == "ClientPlatform.java":
                text = text.replace("boolean BOP = true", "boolean BOP = false")
            if file.name == "FoliageReborn.java":
                text = text.replace("import net.neoforged.fml.ModLoadingContext;", "import net.neoforged.fml.ModContainer;")
                text = text.replace("public FoliageReborn()", "public FoliageReborn(ModContainer container)")
                text = text.replace("ModLoadingContext.get().registerConfig", "container.registerConfig")
            if file.name == "ForgeEvents.java":
                text = text.replace("import net.neoforged.neoforge.event.TickEvent;",
                                    "import net.neoforged.neoforge.client.event.ClientTickEvent;")
                text = text.replace("TickEvent.ClientTickEvent event", "ClientTickEvent.Post event")
                text = text.replace("        if (event.phase != TickEvent.Phase.END) return;\n", "")
            if file.name == "FoliageScreen.java":
                text = text.replace("import net.neoforged.neoforge.client.ConfigScreenHandler;",
                                    "import net.neoforged.neoforge.client.gui.IConfigScreenFactory;")
                text = text.replace("ConfigScreenHandler.ConfigScreenFactory", "IConfigScreenFactory")
                text = text.replace("() -> new IConfigScreenFactory(FoliageScreen::new)",
                                    "(IConfigScreenFactory) (container, parent) -> new FoliageScreen(parent)")
                start = text.index("        var path = key.getPath();")
                end = text.index("\n    }", start)
                text = text[:start] + "        key.set(value);" + text[end:]
            if file.name == "LeafModel.java":
                start = text.index("    @Override\n    public boolean useAmbientOcclusion(BlockState state, RenderType layer)")
                end = text.index("    @Override\n    public boolean useAmbientOcclusion()", start)
                text = text[:start] + """    @Override
    public net.neoforged.neoforge.common.util.TriState useAmbientOcclusion(
            BlockState state, ModelData data, RenderType layer) {
        return ClientModels.enabled(block) ? net.neoforged.neoforge.common.util.TriState.FALSE
                : super.useAmbientOcclusion(state, data, layer);
    }

""" + text[end:]
            target = destination / file.relative_to(ROOT / folder)
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text(text, encoding="utf-8")

if __name__ == "__main__":
    import sys
    prepare(Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "build/neoforge/sources")
