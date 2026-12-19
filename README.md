# Foliage Reborn

**v1.0.0 Â· Minecraft Java Edition 1.20.1 and 1.21.1 Â· Forge and Fabric Â· Client-side**

Foliage Reborn gives eight kinds of trees fuller, layered leaves in Minecraftâ€™s pixel-art style. Sprays overlap at the edges of the canopy, mangrove leaves hang over the roots, and cherry branches carry blossoms in several shades of pink.

![Mixed forest in Foliage Reborn 0.9.0 with Bliss shaders](docs/images/forest-0.9.0.png)

*Shown with Bliss shaders. Shaders are optional.*

## How to install

Choose the JAR matching your Minecraft profile. Use only one loader and one matching JAR.

| Minecraft | Loader | Java | JAR |
| --- | --- | --- | --- |
| 1.20.1 | Fabric Loader 0.19.5 | 17 | `foliage-reborn-fabric-1.20.1-1.0.1.jar` |
| 1.20.1 | Forge 47.4.20 | 17 | `foliage-reborn-forge-1.20.1-1.0.0.jar` |
| 1.21.1 | Forge 52.1.0 | 21 | `foliage-reborn-forge-1.21.1-1.0.0.jar` |
| 1.20.1 | NeoForge 47.1.106 (legacy) | 17 | `foliage-reborn-neoforge-1.20.1-1.0.1.jar` |
| 1.21.1 | NeoForge 21.1.247 | 21 | `foliage-reborn-neoforge-1.21.1-1.0.1.jar` |

Close Minecraft, remove any previous Foliage Reborn JAR and place the matching file in your profileâ€™s `mods` folder. Launch the matching profile and open any world. Foliage Reborn applies automatically to existing trees and leaf blocks you place yourself.

## Try it in your world

Try placing **oak, birch, spruce, jungle, acacia, dark oak, mangrove, and cherry** leaves side by side in Creative mode. Cherry mixes eight textures, including three branches with exposed bark and scattered blossoms. Oak uses six textures and the remaining species use five each. Nearby trees show more detail than distant ones. Azalea and flowering azalea keep their usual appearance.

The mod changes only what you see. Leaf blocks behave and drop items as usual. No extra mods or resource packs are required.

## Shape your trees

On Fabric, press **F8** in a world. On Forge and NeoForge, open **Mods â†’ Foliage Reborn â†’ Config**. Select **Canopy settings**. The first five controls affect all eight species. **Cherry branches** affects only cherry trees. Choose **Done** to rebuild the foliage. Large worlds may pause briefly.

| Setting | Default | Effect |
| --- | --- | --- |
| Density | 100% | Adds or removes optional nearby sprays while preserving corner coverage. |
| Clustering | 100% | Higher values pull outer sprays closer to each blockâ€™s center. |
| Spray size | 100% | Scales outer sprays uniformly. |
| Rotation | 0Â° | Turns the sprays around the vertical axis. |
| Tilt | 0Â° | Positive angles lower the tips. Negative angles raise them. |
| Cherry branches | 65% | Sets the share of outer cherry sprays with visible wood. Lower it for more flowers. |

![Cherry canopy in Forge 1.20.1 with Bliss](docs/images/cherry-1.0.0.png)

## Brush past the leaves

Walk along a hedge or lead an animal past it. The outer leaves bend as you brush against them and settle back in about 0.6 seconds by default. The effect also follows other players. Spectators leave the foliage still.

On Fabric, press **F8**. On Forge and NeoForge, open **Mods â†’ Foliage Reborn â†’ Config**. To open the same menu while playing, assign **Foliage Reborn settings** under **Options â†’ Controls â†’ Key Binds â†’ Miscellaneous**. The shortcut starts unbound.

- Toggle **Players** and **Mobs** separately. **Bend** controls how far the tips move. **Reach** extends the effect beyond the body, with 100% equal to one block.
- **Recovery** sets how long the movement lasts in ticks, with 20 ticks per second. **Tracking** limits how far from the camera the mod looks for movement.
- Choose **Done** to apply and save. **Cancel** discards edits. To restore the original settings, choose **Defaults** and then **Done**.

Fabric saves settings in `config/foliagereborn.properties`. Close the game before editing this file. Fabric API is optional. Fabric 1.0.1 also supports the Sodium 0.5.8 chunk renderer. Tested with Sodium 0.5.8, Indium 1.0.30, Fabric API 0.92.2, Iris 1.7.0 and Distant Horizons 2.1.0-a, without an active shader pack. Distant Horizons distant terrain uses its own representation. Active Iris shader packs have not been verified.

You can also close the game and edit `config/foliagereborn-client.toml` in your Forge or NeoForge profile after the first launch. The file lists each setting and its range under `[interaction]`, `[wind]` and `[canopy]`.

## Wind and weather

Watch the tips of a sunlit branch on a clear day, then look again during a storm. With shader packs off, the leaves sway in groups, moving more in rain and most during thunderstorms. The wood stays still. Motion fades with distance and in deep shade.

The built-in wind works on Forge and with Embeddium 0.3.31. Adjust its strength, range and weather response in the menu. Turn **Wind** off to see contact movement on its own.

An active shader pack controls its own wind. On Minecraft 1.20.1, leaf contact was tested with Bliss on Oculus 1.8.0 and Embeddium 0.3.31. Shader packs on 1.21.1 have not been verified. For troubleshooting, the legacy Java argument `-Dfoliagereborn.disableWind=true` disables both motion effects from this mod on restart.


## Building the NeoForge ports

The ports use the existing textures, geometry, LOD and motion code. Loader adapters are generated at build time, so changes to the shared renderer also reach NeoForge.

For Minecraft 1.21.1, run `gradlew.bat -p neoforge build` with Java 21 and Python available. An offline build against an installed NeoForge 21.1.247 client is available through `tools/BuildNeoForge121.ps1 -Install <Minecraft Install folder> -Jdk <JDK 21 folder>`.

For legacy Minecraft 1.20.1, use `tools/BuildNeoForge1201.ps1 -Install <Minecraft Install folder> -Jdk <JDK 17 folder> -Renamer <ForgeAutoRenamingTool all.jar>`. This requires an installed NeoForge 47.1.106 client. The script uses its mappings and runtime libraries and keeps the original Forge package names required by that loader.

Both offline build scripts were used to create the release JARs. The ModDevGradle route has not been verified. NeoForge tests used the standard renderer with no shader pack. Compatibility with Sodium, Embeddium or Iris on NeoForge has not been verified.
