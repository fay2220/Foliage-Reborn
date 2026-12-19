# Foliage Reborn development notes

## 🛠️ Compatibility

| Component | Status |
|---|---|
| Minecraft Java 1.20.1 | ✅ Supported |
| Minecraft Java 1.21.1 | Tested on Forge 52.1.0 with Java 21, stock renderer |
| Forge 47.4.20 | ✅ Tested |
| Java 17 | ✅ Supported |
| Embeddium 0.3.31 | ✅ Tested |
| Oculus 1.8.0 | ✅ Tested |
| Bliss Shader 2.1.1 | ✅ Tested with v0.3.0 through v0.10.0 |
| Bliss Shader 2.1.2 | Tested with the v0.2.0 baseline |
| Oak, Birch and Spruce Leaves | ✅ Supported |
| Jungle, Acacia, Dark Oak, Mangrove and Cherry Leaves | ✅ Supported |
| Azalea and Flowering Azalea Leaves | 🚧 Planned |
| Photon Shader | 📋 Pending testing |
| Eclipse Shader | 📋 Pending testing |

The mod modifies client-side rendering. Vanilla block behavior and collision remain unchanged.

Multiplayer compatibility is intended for vanilla servers, with live server connection testing still pending.

---

## 🗺️ Roadmap

### Current build — v1.0.0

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

### Proposed next phase — complete the vanilla leaf set

- [ ] Give azalea and flowering azalea distinct shapes and preserve the pink flowers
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

The build includes `checkLod`, a standalone Java check for section changes, threshold crossings, negative coordinates and teleports. Run it separately with `.\gradlew.bat checkLod` on Windows or `sh gradlew checkLod` on macOS and Linux.

For the fixed 10 × 6 leaf panel comparison, see the [capture settings](PROJECT_HISTORY.md#oak-panel-measurement). Run `java tools/MeasureOak.java` followed by the paths to the shader-free PNGs. The tool uses the JDK alone and is separate from the mod.

For comparisons, add one JVM argument at a time and restart Minecraft. Remove the argument to restore the defaults. Lighting effects depend on the renderer and shader pack.

| JVM argument | Effect |
|---|---|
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
