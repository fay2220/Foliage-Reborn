"""Check the shipped NeoForge 1.21.1 JAR, including optional render integrations."""
import json
import sys
from pathlib import Path
from zipfile import ZipFile


def check(artifact):
    resources = Path(__file__).resolve().parents[1] / "src/bop/resources"
    with ZipFile(artifact) as jar:
        # javac folds a false ClientPlatform.BOP guard away, including the mod ID.
        if b"biomesoplenty" not in jar.read("dev/foliagereborn/FoliageReborn.class"):
            raise ValueError("NeoForge adapter lost the optional BOP check")
        models = list(resources.glob("assets/foliagereborn/models/block/bop/*.json"))
        if not models:
            raise ValueError("BOP model sources missing")
        for model in models:
            data = jar.read(model.relative_to(resources).as_posix())
            namespace, path = json.loads(data)["textures"]["particle"].split(":")
            jar.getinfo(f"assets/{namespace}/textures/{path}.png")
        jar.getinfo("META-INF/foliagereborn-bop.txt")
        metadata = jar.read("META-INF/neoforge.mods.toml").decode()
        for config in ("foliagereborn.mixins.json", "foliagereborn.neoforge.mixins.json"):
            if config not in metadata:
                raise ValueError(f"Missing mixin declaration for {config}")
            spec = json.loads(jar.read(config))
            for mixin in spec["client"]:
                jar.getinfo((spec["package"] + "." + mixin).replace(".", "/") + ".class")
        print(f"Verified {len(models)} BOP model/texture pairs and NeoForge mixins")


if __name__ == "__main__":
    check(Path(sys.argv[1]))
