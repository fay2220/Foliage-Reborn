# Foliage Reborn development notes

## 🛠️ Compatibility

| Component | Status |
|---|---|
| Minecraft Java 1.20.1 | ✅ Supported |
| Forge 47.4.20 | ✅ Tested |
| Java 17 | ✅ Supported |
| Embeddium 0.3.31 | ✅ Tested |
| Oculus 1.8.0 | ✅ Tested |
| Bliss Shader 2.1.1 | ✅ Tested with v0.3.0 through v0.7.1 |
| Bliss Shader 2.1.2 | Tested with the v0.2.0 baseline |
| Oak, Birch and Spruce Leaves | ✅ Supported |
| Other Leaf Types | 🚧 Planned |
| Photon Shader | 📋 Pending testing |
| Eclipse Shader | 📋 Pending testing |

The mod modifies client-side rendering. Vanilla block behavior and collision remain unchanged.

Multiplayer compatibility is intended for vanilla servers, with live server connection testing still pending.

---

## 🗺️ Roadmap

### Current Build — v0.7.1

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

### Future Updates

- [ ] Jungle Leaves
- [ ] Acacia Leaves
- [ ] Dark Oak Leaves
- [ ] Mangrove Leaves
- [ ] Cherry Leaves
- [ ] Azalea and Flowering Azalea Leaves
- [ ] Dynamic wind animation
- [ ] Weather-responsive foliage
- [ ] Player and mob interaction
- [ ] Expanded shader compatibility

---

## Distance-based detail

The client measures the 3D distance from the camera to the center of each 16 × 16 × 16 section. It updates the distance grid after about four blocks of movement. These are the thresholds when moving toward and away from the trees.

| Detail | Moving closer | Moving away | Ordinary exposed leaf block |
|---|---|---|---|
| Full | Within 48 blocks | Through 56 blocks | 24–32 quads, identical to v0.6.0 |
| Medium | Within 80 blocks | Through 88 blocks | 24 quads, six folds |
| Far | Beyond 80 blocks | Beyond 88 blocks | 12 quads, six double-sided planes |

Log attachments, snow and hanging spruce tips keep their shape at every distance. The wider attachment applies only to leaves directly touching a block tagged `minecraft:logs`. Ordinary planks and walls keep their previous clearance.

Fully enclosed leaves use eight quads at full or medium detail and four at far detail. The two thresholds per boundary reduce switching when moving back and forth. A fast camera move can briefly show the previous detail while the renderer rebuilds sections. Terrain and shader shadows use the same geometry.

See the [Phase 3 measurements](PROJECT_HISTORY.md#phase-3-distance-based-detail-in-v070) for the test setup and results. The mod requires no additional libraries.

## 💻 Development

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

The compiled mod will be generated in `build/libs/`.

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
