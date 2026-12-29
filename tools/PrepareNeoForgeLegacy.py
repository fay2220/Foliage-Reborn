"""Stage the one legacy NeoForge API adapter and its resource metadata."""
from pathlib import Path
import sys
root = Path(__file__).resolve().parent.parent
out = Path(sys.argv[1])
for folder in ("src/main/java", "src/mc1.20.1/java"):
    for file in (root / folder).rglob("*.java"):
        text = file.read_text(encoding="utf-8")
        if file.name == "ClientPlatform.java":
            text = text.replace("boolean BOP = true;", "boolean BOP = false;")
        if file.name == "FoliageScreen.java":
            text = text.replace("ConfigScreenFactory(FoliageScreen::new)",
                                "ConfigScreenFactory((mc, parent) -> new FoliageScreen(parent))")
        target = out / "java" / file.relative_to(root / folder)
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(text, encoding="utf-8")
resources = out / "resources"
(resources / "META-INF").mkdir(parents=True, exist_ok=True)
text = (root / "src/main/resources/META-INF/mods.toml").read_text(encoding="utf-8")
for name, value in dict(release=sys.argv[2], loaderRange="[47,48)", forgeRange="[47.1.106,48)",
                        minecraftVersion="1.20.1").items():
    text = text.replace("${" + name + "}", value)
(resources / "META-INF/mods.toml").write_text(text, encoding="utf-8")
(resources / "pack.mcmeta").write_text(
    '{"pack":{"pack_format":15,"description":"Foliage Reborn"}}', encoding="utf-8")
(out / "MANIFEST.MF").write_text("MixinConfigs: foliagereborn.mixins.json\n", encoding="ascii")
