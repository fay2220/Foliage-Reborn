# Foliage Reborn

**Client-side · v1.5.1 for Forge, Fabric and NeoForge 1.21.1 · v1.3.0 for NeoForge 1.20.1**

Foliage Reborn gives ten types of leaves a fuller, layered look in Minecraft’s pixel-art style. Sprays overlap at the edges of the canopy, mangrove leaves hang over the roots, and cherry branches carry blossoms in several shades of pink.

![Mixed forest in Foliage Reborn 0.9.0 with Bliss shaders](docs/images/forest-0.9.0.png)

*Shown with Bliss shaders. Shaders are optional.*

## 🌿 [Interactive leaf guide · คู่มือ Foliage Reborn ภาษาไทย](docs/LEAF_GUIDE.html)

Compare regular and small leaves, rotate all ten models, and check the FPS measurements and known issues. The Thai guide also includes a developer section on geometry, textures, and testing.

**On GitHub**, choose **Code → Download ZIP**, extract the folder, then open `docs/LEAF_GUIDE.html` in your browser. Keep `docs/images` alongside the guide for the in-game screenshots.

**วิธีเปิดคู่มือ** เลือก **Code → Download ZIP** บน GitHub แตกไฟล์ทั้งโฟลเดอร์ แล้วเปิด `docs/LEAF_GUIDE.html` ในเบราว์เซอร์เพื่อหมุนดูช่อใบและเปรียบเทียบขนาดได้แบบออฟไลน์

## How to install

Choose the JAR matching your Minecraft profile. Use only one loader and one matching JAR.

| Minecraft | Loader | Java | JAR |
| --- | --- | --- | --- |
| 1.20.1 | Fabric Loader 0.19.5 | 17 | `foliage-reborn-fabric-1.20.1-1.5.1.jar` |
| 1.21.1 | Fabric Loader 0.19.5 + Fabric API | 21 | `foliage-reborn-fabric-1.21.1-1.5.1.jar` |
| 1.20.1 | Forge 47.4.20 | 17 | `foliage-reborn-forge-1.20.1-1.5.1.jar` |
| 1.21.1 | Forge 52.1.0 | 21 | `foliage-reborn-forge-1.21.1-1.5.1.jar` |
| 1.21.11 | Forge 61.2.6 | 21 | `foliage-reborn-forge-1.21.11-1.5.1.jar` |
| 26.2 | Forge 65.1.10 | 25 | `foliage-reborn-forge-26.2-1.5.1.jar` |
| 26.3 | Forge 66.1.13 | 25 | `foliage-reborn-forge-26.3-1.5.1.jar` |
| 1.20.1 | NeoForge 47.1.106 (legacy) | 17 | `foliage-reborn-neoforge-1.20.1-1.3.0.jar` |
| 1.21.1 | NeoForge 21.1.247 / 21.1.267 | 21 | `foliage-reborn-neoforge-1.21.1-1.5.1.jar` |

Close Minecraft, remove any previous Foliage Reborn JAR and place the matching file in your profile’s `mods` folder. Launch the matching profile and open any world. Foliage Reborn applies automatically to existing trees and leaf blocks you place yourself.

## Try it in your world

Try **oak, birch, spruce, jungle, acacia, dark oak, mangrove, cherry, azalea and flowering azalea** in Creative mode.

By default, each leaf block has a 20% chance of showing a branch with bark matching the log. The three variations are equally likely, from sparse tips to a leafy twig. Several branches of the same kind can appear on one tree, and their positions stay the same when you reload the world. Azaleas use oak bark.

The mod changes only what you see. Leaf blocks behave and drop items as usual. The JAR supplies its own foliage textures.

### Biomes O' Plenty

Foliage Reborn detects supported Biomes O' Plenty leaves automatically. BOP is optional. Install BOP, GlitchCore and TerraBlender for the same Minecraft version and loader. For BOP on Fabric, also install Fabric API.

| Minecraft | Biomes O' Plenty | Leaf types covered | GlitchCore | TerraBlender |
| --- | --- | ---: | --- | --- |
| 1.20.1 (Forge) | 19.0.0.96 | 21 | 0.0.1.1 | 3.0.1.10 |
| 1.20.1 (Fabric) | [19.0.0.96](https://modrinth.com/mod/biomes-o-plenty/version/eZaag2ca) | 21 | 0.0.1.1 | 3.0.1.11 |
| 1.21.1 (Fabric) | [21.1.0.14](https://modrinth.com/mod/biomes-o-plenty/version/fhyqphwv) | 21 | 2.1.0.2 | 4.1.0.8 |
| 1.21.1 (NeoForge) | 21.1.0.14 | 21 | 2.1.0.2 | 4.1.0.8 |
| 1.21.1 (Forge) | [21.1.0.14](https://www.curseforge.com/minecraft/mc-mods/biomes-o-plenty/files/8288119) | 21 | 2.1.0.0 | 4.1.0.8 |
| 1.21.11 | [21.11.0.31](https://www.curseforge.com/minecraft/mc-mods/biomes-o-plenty/files/7718909) | 20 | 21.11.0.4 | 21.11.0.0 |
| 26.2 | [26.1.2.0.43 for 26.2](https://www.curseforge.com/minecraft/mc-mods/biomes-o-plenty/files/8427808) | 20 | 26.2.0.0.0 | 26.2.0.0.2 |
| 26.3 | [26.3.0.0.21](https://www.curseforge.com/minecraft/mc-mods/biomes-o-plenty/files/10265529) | 20 | 26.3.0.0.5 | 26.3.0.0.9 |

The count is by tree leaf block type. Willow states and tree size variants share a count. Bramble foliage is outside the integration.

The 1.20.1 and 1.21.1 builds cover these leaf types.

- **Origin, Flowering Oak, Cypress, Snowblossom, Rainbow Birch, Fir and Pine**
- **Red Maple, Orange Maple, Yellow Maple, Redwood, Mahogany, Jacaranda and Palm**
- **Willow, Dead, Magic, Umbran, Hellbark, Empyreal and Null**

For the tested BOP builds on 1.21.11, 26.2 and 26.3, Rainbow Birch is absent and Origin is named Origin Oak. The tested 26.3 build has Pink, Magenta and Purple Maple in place of Red, Orange and Yellow Maple.

Willow supports regular and mossy states where BOP provides them. Null's magenta and black colors follow the original BOP tree.

Known renamed IDs such as Origin Oak resolve automatically. Unavailable or incompatible block IDs are skipped individually.

Open the settings with **F8** on Fabric or **Mods → Foliage Reborn → Config** on Forge and NeoForge. Choose **Biomes O' Plenty**, then use **Next** and **Previous** to browse up to six types per page. Turn off a single species or turn **Enable BOP foliage** off to restore the original models while keeping your choices. Select **Done** to apply. The button appears when at least one supported type is available. Forge and NeoForge save these settings under `[biomesoplenty]` in `config/foliagereborn-client.toml`.

BOP follows **Canopy → Leaf size** by default. Turn **Use global size** off to adjust the BOP slider separately. Your independent size is remembered when you turn the link back on. They share the wind, rain and movement controls. With a shader pack active, the pack handles wind. Waving on individual modded blocks depends on the pack.

Thanks to Forstride for permission to use BOP leaf and bark references for this integration.

On Fabric, press **F8** in a world to configure rain drips, motion, canopy shape and individual leaf types. The **Biomes O' Plenty** button appears when supported leaves are detected. Fabric saves its settings in `config/foliagereborn.properties`. For 1.21.1 install **Fabric API** alongside the mod. The 1.21.1 Fabric build targets the stock renderer. The Sodium adapter is for 1.20.1 and Sodium 0.5.8.

Foliage Reborn supplies the geometry of enabled leaves. Another mod or pack that replaces those same models can change the result. On Forge and NeoForge, turn off the affected type to use its original model.

## After the rain

Watch the underside of a tree during rain. Translucent drops gather at leaf tips and fall, gradually tapering off for about ten seconds after rain stops. A roof above the leaves keeps them dry. The effect runs automatically within ten blocks of the camera and limits visible leaf drops to 40 at a time. Shader packs can change how the drops catch the light.

## Choose your leaf types

Open **Mods → Foliage Reborn → Config** on Forge or NeoForge. In **Leaf types**, turn off any species to restore its original game or resource pack model. In **Motion**, turn **Rain drips** off to stop the water effect without changing wind or weather settings. Choose **Done** to save and refresh the world, **Cancel** to discard edits, or **Defaults** to reset all pages.

## Choose a leaf size

Open **Mods → Foliage Reborn → Config → Canopy → Leaf size**. In v1.5.1, pick 50–100% in steps of 10 and choose **Done**. The default is **100%**. Try **80%** for finer detail. **60%** matches the previous small leaves setting for vanilla trees. Previous values below 50% are raised to 50%. The canopy is most open at 50%. Smaller leaves can cost more to render, especially up close.

The slider scales the full artwork. Trunk joins, hanging supports and snow supports keep a minimum reach to prevent gaps. **Outer cluster size** separately adjusts the outer sprays. Existing Forge and NeoForge 1.21.1 settings migrate from `smallCards` to `leafSize` under `[canopy]` in `config/foliagereborn-client.toml`. To keep BOP at the original size, set `useGlobalLeafSize = false` and `leafSize = 100` under `[biomesoplenty]`.

![Leaf size set to 80% in Forge 1.21.1](docs/images/canopy-1.6.png)

[Read the changelog](CHANGELOG.md)

## Shape your trees

On Fabric, press **F8** in a world. On Forge and NeoForge, open **Mods → Foliage Reborn → Config**. Select **Canopy**. The first five controls affect all enabled species. **Cherry branches** affects only cherry trees. Choose **Done** to rebuild the foliage. Large worlds may pause briefly.

| Setting | Default | Effect |
| --- | --- | --- |
| Leaf density | 100% | Adds or removes optional nearby sprays while preserving corner coverage. |
| Clustering | 100% | Higher values pull outer sprays closer to each block’s center. |
| Outer cluster size | 100% | Scales outer sprays uniformly. |
| Rotation | 0° | Turns the sprays around the vertical axis. |
| Tilt | 0° | Positive angles lower the tips. Negative angles raise them. |
| Cherry branches | 65% | Adjusts the original sparse blossom sprays. Cherry can still show these sprays when Branch chance is 0%. |
| Branch chance (Forge) | 20% | Selects how often a leaf block shows a twig. At 0% the extra twigs are off, 20% selects about one block in five, and 100% selects every enabled leaf block. |

Open **Mods → Foliage Reborn → Config → Canopy → Branch chance**, then select **Done**. You can also set `branchChance = 20` under `[canopy]` in `config/foliagereborn-client.toml` with the game closed. Use a whole number from 0 to 100. This changes the appearance of enabled vanilla and BOP leaves, including existing trees. It never places new blocks or changes drops.

![Cherry canopy in Forge 1.20.1 with Bliss](docs/images/cherry-1.0.0.png)

## Brush past the leaves

Walk along a hedge or lead an animal past it. The outer leaves bend as you brush against them and settle back in about 0.6 seconds by default. The effect also follows other players. Spectators leave the foliage still.

On Forge and NeoForge, open **Mods → Foliage Reborn → Config**. On Fabric and Forge 26.3, press **F8** in a world. Other Forge and NeoForge builds let you assign **Foliage Reborn settings** under **Options → Controls → Key Binds → Miscellaneous**. The shortcut starts unbound.

- Toggle **Player contact** and **Mob contact** separately. **Bend strength** controls how far the tips move. **Contact reach** shows the extra distance beyond the body in blocks.
- **Recovery time** shows how long the leaves take to settle in seconds. **Tracking range** shows how far from the camera the mod looks for movement in blocks. The config file still stores recovery in ticks and contact reach in hundredths of a block.
- Choose **Done** to apply and save. **Cancel** discards edits. To restore the original settings, choose **Defaults** and then **Done**.

Fabric saves settings in `config/foliagereborn.properties`. Close the game before editing this file. On 1.20.1 Fabric API is optional. Fabric 1.0.1 also supports the Sodium 0.5.8 chunk renderer. Tested with Sodium 0.5.8, Indium 1.0.30, Fabric API 0.92.2, Iris 1.7.0 and Distant Horizons 2.1.0-a, without an active shader pack. Distant Horizons distant terrain uses its own representation. Active Iris shader packs have not been verified.

You can also close the game and edit `config/foliagereborn-client.toml` in your Forge or NeoForge profile after the first launch. The file lists each setting and its range under `[interaction]`, `[wind]`, `[canopy]`, `[rain]` and `[leaves]`.

## Wind and weather

Watch the tips of a sunlit branch on a clear day, then look again during a storm. With shader packs off, the leaves sway in groups, moving more in rain and most during thunderstorms. The wood stays still. Motion fades with distance and in deep shade.

The built-in wind works on Forge and with Embeddium 0.3.31. Adjust its strength, range and weather response in the menu. Turn **Wind** off to see contact movement on its own.

An active shader pack controls its own wind. On Minecraft 1.20.1, leaf contact was tested with Bliss on Oculus 1.8.0 and Embeddium 0.3.31. On NeoForge 1.21.1 with Sodium 0.8.15 and Iris 1.8.14-beta.1, the mod supplies wind and contact when shaders are off. With QuietLight Phase 1 enabled, the mod supplies contact and leaves wind to the pack. For troubleshooting, the legacy Java argument `-Dfoliagereborn.disableWind=true` disables both motion effects from this mod on restart.

The Forge builds for 1.21.11, 26.2 and 26.3 were tested with the stock renderer. Shader packs and third-party renderers still need compatibility testing on these three versions.

## Building Forge for 1.21.11, 26.2 and 26.3

Install the Forge versions in the table and make sure the matching game versions and libraries are present. With Python 3.10 or newer and JDK 25 available, run `python tools/BuildModernForge.py`. Set `MC_HOME` to your Minecraft installation and `JDK25` to your JDK folder if you use a different path from the script's CurseForge defaults. Pass a Minecraft version to build only that JAR. Output goes to `build/distributions/<minecraft>/forge/`.


## Building the NeoForge ports

The ports use the existing textures, geometry, LOD and motion code. Loader adapters are generated at build time, so changes to the shared renderer also reach NeoForge.

For Minecraft 1.21.1, run `gradlew.bat -p neoforge build` with Java 21 and Python available. An offline build against an installed NeoForge 21.1.247 client is available through `tools/BuildNeoForge121.ps1 -Install <Minecraft Install folder> -Jdk <JDK 21 folder>`.

For legacy Minecraft 1.20.1, use `tools/BuildNeoForge1201.ps1 -Install <Minecraft Install folder> -Jdk <JDK 17 folder> -Renamer <ForgeAutoRenamingTool all.jar>`. This requires an installed NeoForge 47.1.106 client. The script uses its mappings and runtime libraries and keeps the original Forge package names required by that loader.

Both offline build scripts were used to create the release JARs. Both 1.21.1 build paths run a packaging check for BOP detection, models, textures and mixin classes. The ModDevGradle route has not been verified. On Minecraft 1.21.1, NeoForge 21.1.267 loaded all 21 BOP leaf types with Sodium 0.8.15, Iris 1.8.14-beta.1 and QuietLight Phase 1. Other packs and Embeddium on NeoForge remain unverified.
