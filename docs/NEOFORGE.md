# NeoForge ports

Minecraft 1.20.1 targets legacy NeoForge 47.1.106 with Java 17. Minecraft 1.21.1 targets NeoForge 21.1.247 with Java 21. Install only the matching JAR in a client profile.

The 1.20.1 port retains the Forge package namespace required by that loader and adapts the config screen factory's two-argument callback. The 1.21.1 adapters use NeoForge model data, TriState ambient occlusion, client post-tick events, ModContainer configuration registration, ExtendedSlider and IConfigScreenFactory. Adapter generation keeps the original geometry, texture files, tinting, LOD and motion algorithms shared.

## Building

Run the checked offline builders from PowerShell with a corresponding NeoForge client installed.

- `tools/BuildNeoForge1201.ps1 -Install <Minecraft Install> -Jdk <JDK 17> -Renamer <ForgeAutoRenamingTool all.jar>`
- `tools/BuildNeoForge121.ps1 -Install <Minecraft Install> -Jdk <JDK 21>`

Output folders are `build/neoforge-legacy/libs` and `build/neoforge/libs`. These scripts were executed successfully and their resulting JARs were used for game tests.

A standard ModDevGradle project for 1.21.1 is in `neoforge`. It runs the same adapter generator. Run `gradlew.bat -p neoforge build` with Java 21 and Python. This Gradle route has not been verified.

## Verification after v1.2.2

Both offline builds compile the shared ten-type renderer. Both clients loaded 74 motion sprites and passed the rain and leaf switch scene with the standard renderer. On 1.20.1, a test pack replaced all 84 images with synthetic 128 × 128 cutouts. The lookup switched to 128-texel tiles and the terrain shader bound successfully. See [development notes](DEVELOPMENT.md) for the loader matrix.

## Original v1.0.1 verification

Both release JARs were loaded in isolated Minecraft profiles with only a separate test helper. Tests entered a flat world, rendered a cherry canopy, opened canopy settings, changed density, clustering, size, rotation, tilt and cherry branches, saved changes, then restored defaults. A second scene showed all eight leaf species. Model bake logs reported all eight species and 36 outer motion sprites. Built-in motion shader bindings were active.

The test helper is excluded from the release JARs. Assets are taken directly from the existing shared resources. The tests do not establish pixel-identical lighting between loaders.

Shader packs and third-party renderers on NeoForge have not been tested. Existing Forge/Fabric compatibility results do not establish NeoForge compatibility. Dedicated server installation is outside this client mod's supported use.

Legacy NeoForge 1.20.1 is discontinued. See [the NeoForge team's explanation](https://github.com/neoforged/NeoForge/issues/2019). This build explicitly supports the installed legacy runtime. NeoForge 1.21.1 development requirements are documented in the [official guide](https://docs.neoforged.net/docs/1.21.1/gettingstarted/).
