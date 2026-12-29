# Foliage Reborn development notes

## 🛠️ Compatibility

Forge and NeoForge v1.3.0 include both leaf sizes in one JAR per target. The earlier compatibility checks below cover the v1.2.2 baseline. Fabric v1.2.2 targets the same two game versions. See [project history](PROJECT_HISTORY.md) for the scope of earlier tests.

| Minecraft | Loader | Java | Local verification after v1.2.2 |
|---|---|---|---|
| 1.20.1 | Forge 47.4.20 build, 47.4.29 client | 17 | Stock terrain binding and ten species. Embeddium 0.3.31 + Oculus 1.8.0 + Bliss Stable bound the pack contact uniforms. |
| 1.20.1 | NeoForge 47.1.106 | 17 | Stock renderer, synthetic 128 × 128 resource pack, rain and leaf switches |
| 1.21.1 | Forge 52.1.0 | 21 | Stock terrain binding, rain, disabling Oak, cancel and restore defaults |
| 1.21.1 | NeoForge 21.1.247 | 21 | Stock terrain binding, rain, disabling Oak, cancel and restore defaults |
| 1.20.1 | Fabric Loader 0.19.5 | 17 | Local remap, Sodium 0.5.8, Fabric API 0.92.2, eight types and F8 menu, shaders off |

Fabric v1.2.2 supports all ten leaf types, mixed branches, rain drips and F8 settings. Use JDK 17 with `gradlew.bat -p fabric build -Pmc=1.20.1` or JDK 21 with `gradlew.bat -p fabric build -Pmc=1.21.1`. Both builds use shared leaf geometry and movement. 1.20.1 supports the Sodium 0.5.8 adapter. On 1.21.1 install Fabric API for resource loading and use the stock renderer. Builds are staged under `build/distributions/<minecraft>/<loader>/`.

Bliss, Photon v1.4 and Eclipse Unstable were tested for rain drips on Forge 1.20.1 in v1.1.0. Active Iris packs, 1.21.1 shader packs and live multiplayer remain unverified. All builds are client-only.

### Adding optional leaves

Forge 1.20.1 and 1.21.1 resolve BOP blocks during model registration. Forge 1.21.11, 26.2 and 26.3 resolve them after block registration and bake from the block atlas. Both paths use `OptionalLeaves.register` and skip unrecognized IDs. Origin and Origin Oak share the same textures and setting. Bramble uses a different block class and keeps its original appearance.

Edit the shared `SprigMeshes.Bop` catalog, matching translations, and `tools/GenerateBopSprays.java` to extend the integration. The 26.3 Pink, Magenta and Purple Maple textures have their own palettes. See the [BOP compatibility matrix](../README.md#biomes-o-plenty-on-forge) for matching BOP, GlitchCore and TerraBlender builds.

For Forge 1.21.1, use `gradlew.bat -Pmc=1.21.1 build` or `tools/BuildForge121.ps1` with Java 21 and a Forge 52.1.0 client installation. For the three newer Forge targets, run `python tools/BuildModernForge.py 1.21.11 26.2 26.3` with the corresponding client and Java 25 build tools available. Each build stages its JAR in `build/distributions/<game>/forge`.

### Diagnosing movement

Check `logs/latest.log` after entering a world. The atlas line reports indexed sprays, tile size and maximum probe count. A successful uniform upload logs `Foliage motion OK`. The pack path provides contact only. A missing binding after 200 world ticks produces a warning that clears on a successful bind. The settings header also shows when motion is disabled or the atlas cannot be indexed. A binding confirms shader integration. Inspect motion in game to judge its strength.

The lookup stores two rectangles per integer vector and adapts tile size to the actual atlas on reload. It supports up to 256 distinct moving rectangles with 16-bit texel bounds. Only motion falls back when the atlas exceeds these limits. Motion mixins are optional. Fabric still requires its core terrain, resource, tick and keyboard hooks.

---

## 🗺️ Roadmap

### v1.1.0 through v1.2.2 on Forge and NeoForge

- [x] Drips during rain and for about ten seconds afterwards
- [x] Azalea and flowering azalea, ten leaf switches and a rain switch
- [x] Three mixed branches per type with a 20% block roll
- [x] Paired square corner sprays at full and medium detail

### v1.0.0

- [x] Port the eight species, LOD, contact, wind and settings to Minecraft 1.21.1
- [x] Add three sparse cherry sprays and six canopy settings
- [ ] Verify optional shader integrations on 1.21.1

### Phases 7 and 9, v0.10.0

- [x] Bend exposed foliage near moving players and mobs and let it recover
- [x] Expose interaction and wind settings through Forge client config and the in-game menu
- [x] Provide English and Thai labels, tooltips and an optional shortcut
- [x] Check sample limits, camera-relative precision and recovery with `checkContacts` during `build`

### Phase 6 wind and weather, v0.9.0

- [x] Animate exposed leaf tips in the stock Forge and Embeddium terrain shaders
- [x] Increase movement in rain and thunder and fade it in low skylight and at distance
- [x] Keep shader packs in charge of their own terrain and shadow animation

### v0.8.4

- [x] Vary exposed sprays with four-block noise and soften convex canopy corners
- [x] Angle the existing seam sprays across exposed stacks and stagger spruce tips
- [x] Vary the pink of exposed cherry blossoms while retaining the original cutouts
- [x] Measure sky-mask repetition at three distances across four positions per view

### v0.8.3

- [x] Vary the height and direction of each corner spray independently of texture selection
- [x] Move existing decorations across horizontal seams in stacked foliage
- [x] Compare one-block repetition from the side and below on oak and spruce

### v0.8.2

- [x] Add three original 64 × 64 cutouts per species for all eight supported leaves
- [x] Reuse the 16 existing profiles and keep core, snow and log attachment sprites intact
- [x] Compare sprite selection before and after a resource reload

### v0.8.1

- [x] Compare log face visibility against vanilla leaves and a stone control
- [x] Curl foliage around exposed log edges with clearance checks
- [x] Break up cherry ridges with smaller blossom clusters and vary the outer oak sprays

### v0.8.0

- [x] Give jungle, acacia, dark oak, mangrove and cherry their own textures and silhouettes
- [x] Keep biome tint on green leaves and use the blossom colors directly for cherry
- [x] Reuse log contacts, snow handling and all three detail levels

### v0.7.1

- [x] Widen the contact between foliage and logs on all six faces for oak, birch and spruce
- [x] Keep the existing textures, distance thresholds and 32-quad limit

### v0.7.0

- [x] Add three levels of detail for oak, birch and spruce
- [x] Reduce repeated detail changes near distance boundaries and limit section rebuild requests
- [x] Compare geometry, frame times and GPU times against v0.6.0 on Forge and Bliss

### v0.6.0

- [x] Add distinct 64 × 64 pixel-art textures and fold profiles for birch and spruce
- [x] Share terrain rendering, snow contact and log attachment across the three supported species
- [x] Preserve the approved v0.5.4 oak geometry, texture names, tint and lighting

### v0.5.4

- [x] Spread leaf orientations across shallow, diagonal and steep angles
- [x] Fold the outer wings by 25° and limit the longest ridges while preserving UV proportions
- [x] Compare eight camera angles and provide an opt-in canopy lighting experiment

### v0.5.3

- [x] Measure the crown texture's opaque rows whenever resources load
- [x] Attach roots at each adjacent log face while keeping the tips inside the leaf block
- [x] Maintain a maximum of 32 quads even at junctions with multiple logs

### v0.5.2

- [x] Preserve texture proportions across folds and beside solid blocks
- [x] Mix spreading and hanging sprays to keep the canopy full from above and from the side
- [x] Reduce yellow highlights while preserving biome tint and limit brightness jitter to ±2.5%
- [x] Anchor lower sprays beside logs without adding quads or scanning more neighbors

### v0.5.1

- [x] Cover all four corners independently of adjacent oak positions
- [x] Vary orientation, size, UV flips, texture, brightness and depth per panel using position hashes
- [x] Vary decoration omission from 10% to 20% with four-block value noise
- [x] Use eight quads for fully enclosed oak and at most 32 for exposed oak
- [x] Measure sky coverage and one-block autocorrelation with the standalone Java 17 tool in `tools/MeasureOak.java`

### v0.5.0

- [x] Nest oak crowns into real snow layers and preserve the vanilla snow model on all surfaces
- [x] Broaden and shorten hanging tips and soften the ridges of exposed sprays
- [x] Vary edge density over a four-block noise scale and connect exposed oak pairs with a shared fold
- [x] Keep the two existing pixel-art textures, 16 variants and a maximum of 32 baked quads per oak block

### v0.4.0

- [x] Keep the v0.3.0 oak textures, angular folds and biome tint
- [x] Reduce overlapping layers along canopy edges while keeping two crossing folds on isolated blocks
- [x] Shorten protruding tips and narrow the outer sprays

### v0.3.0

- [x] Keep the three folded interior clusters and narrow the outer sprays
- [x] Add hanging leaves below exposed oak blocks and tapered tips along the silhouette
- [x] Blend face and radial vertex normals with stronger smoothing at the tips
- [x] Check resource reloads and multiple viewing angles with shaders off and with Bliss

### Visual Baseline — v0.2.0

- [x] Replace oak leaf cube models
- [x] Add layered 3D foliage
- [x] Create custom pixel-art leaf textures
- [x] Support biome-based coloring
- [x] Test with Bliss Shader

### Next checks

- [ ] Verify target IDs, tint and missing-mod fallback before enabling optional aliases
- [ ] Verify all ten types together at each detail level, with shaders off and with Bliss
- [ ] Measure frame times and section rebuilds during travel through dense forests

### Later work

- [ ] Expanded shader compatibility

---

## Distance-based detail

The client measures the 3D distance from the camera to the center of each 16 × 16 × 16 section. It updates the distance grid after about four blocks of movement. These are the thresholds when moving toward and away from the trees.

| Detail | Moving closer | Moving away | Ordinary exposed leaf block |
|---|---|---|---|
| Full | Within 48 blocks | Through 56 blocks | 24–32 quads, six to eight folds |
| Medium | Within 80 blocks | Through 88 blocks | 24 quads, six folds |
| Far | Beyond 80 blocks | Beyond 88 blocks | 12 quads, six double-sided planes |

Log attachments, snow and hanging spruce tips keep their shape at every distance. The wider attachment applies only to leaves directly touching a block tagged `minecraft:logs`. Ordinary planks and walls keep their previous clearance.

Fully enclosed leaves use eight quads at full or medium detail and four at far detail. The two thresholds per boundary reduce switching when moving back and forth. A fast camera move can briefly show the previous detail while the renderer rebuilds sections. Terrain and shader shadows use the same geometry.

See the [Phase 3 measurements](PROJECT_HISTORY.md#phase-3-distance-based-detail-in-v070) for the test setup and results. The mod requires no additional libraries.

## 💻 Development

See [wind and weather checks](PROJECT_HISTORY.md#phase-6-wind-and-weather-in-v090) for the stock terrain hooks, weather samples, controls and limitations. The release JAR declares the client mixins in its manifest. To compare movement with the same geometry, restart with `-Dfoliagereborn.disableWind=true` and disable shader packs.

### Requirements

- JDK 17
- Gradle Wrapper included in the repository
- Minecraft Forge 1.20.1

### Build

**Windows**

```powershell
.\gradlew.bat build
```

**macOS / Linux**

```bash
sh gradlew build
```

The 1.20.1 mod is generated in `build/libs/`.

For the tested Windows 1.21.1 build, install Forge 52.1.0 in a Minecraft launcher and set `JAVA_HOME` to a JDK 21 installation. Pass the directory containing `versions` and `libraries` to the script. It compiles against the installed Forge client with official runtime names and writes the JAR to `build/1.21.1/libs/`.

```powershell
.\tools\BuildForge121.ps1 -Install "C:\Users\User\curseforge\minecraft\Install"
```

Run `java tools/GenerateSprays.java` from the project root to regenerate the 24 optional fork, fan and spire sprites plus three cherry branches and their particle models. Use `java tools/GenerateSprays.java --cherry-branches` for only the three branches. This overwrites those files. The build uses the checked-in PNGs directly.

The root `gradle.properties` contains `foliageVersion` and `fabricVersion`. The three Gradle projects and offline port scripts use the corresponding release value. Build Fabric with `gradlew.bat -p fabric build` and JDK 17.

The Forge build and GitHub Actions run `checkMeshes` and `checkPanel`. The headless checks compile the production mesh code with test-only Minecraft adapters. They compare vertex buffers in opposite cache insertion orders for ten styles at three detail levels and check UVs, wall bounds, enclosed geometry, the 32-quad limit and wind lookups. The Oak check projects the 10 × 6 panel onto a binary mask using the shipped alpha cutouts. It checks sky fraction, one-block correlation along both axes and large gaps against the v1.2.2 geometry. Inspect `build/verification/meshCheck/oak.png` on failures. This orthographic fixture excludes camera perspective, mipmaps, lighting and shaders. Compare in-game captures separately.

The build includes `checkLod`, a standalone Java check for section changes, threshold crossings, negative coordinates and teleports. Run it separately with `.\gradlew.bat checkLod` on Windows or `sh gradlew checkLod` on macOS and Linux.

For the fixed 10 × 6 leaf panel comparison, see the [capture settings](PROJECT_HISTORY.md#oak-panel-measurement). Run `java tools/MeasureOak.java` followed by the paths to the shader-free PNGs. The tool uses the JDK alone and is separate from the mod.

For comparisons, add one JVM argument at a time and restart Minecraft. Remove the argument to restore the defaults. Lighting effects depend on the renderer and shader pack.

| JVM argument | Effect |
|---|---|
| `-Dfoliagereborn.disableWind=true` | Skip built-in wind and contact hooks. Shader packs retain their own wind. |
| `-Dfoliagereborn.disableLod=true` | Use full detail at every distance and disable LOD rebuild requests. |
| `-Dfoliagereborn.canopyNormals=true` | Bias normals toward the open side of neighboring foliage and upward. The default retains the v0.5.2 block-local blend. |
| `-Dfoliagereborn.shallowFold=true` | Change only the outer fold angle from 25° back to 11.7°. |
| `-Dfoliagereborn.faceNormals=true` | Use flat normals and directional diffuse shading. This takes precedence over canopy normals. |

### Run the Development Client

```powershell
.\gradlew.bat runClient
```

## License

All Rights Reserved. See [mods.toml](../src/main/resources/META-INF/mods.toml).
