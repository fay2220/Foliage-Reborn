# Archived UV crop experiment · Foliage Reborn 1.2.2

These results describe the earlier cropped build. The current experiment scales full sprites. See [the illustrated guide](LEAF_GUIDE.html).

Forge 47.4.29, Minecraft Java 1.20.1, RTX 4060 Ti, 1080 × 660, stock renderer, no shader pack, VSync off, render distance 9. Local run outputs under build/small/comparison include index.html for the 21 matched pairs and metrics.csv for the individual measurements and cameras.

## Reproduce the switch

Choose Canopy → Small cards → Done. The default is off. In the Forge client TOML use smallCards = true under [canopy]. The Fabric properties key is smallCards. The JVM argument -Dfoliagereborn.smallCards=true or false takes precedence. Remove the argument to return control to the menu. Both menu sources were updated. Only the Forge 1.20.1 build was run. The close views use live config changes without a JVM override. The timed runs use separate launches and the wind control sets -Dfoliagereborn.disableWind=true.

## Geometry and checks

* SprigMeshes.java uses CARD_SCALE = 0.60 with tiers 0.552, 0.600, 0.648. UV extent scales with physical size, preserving each host spray's texel pitch. Crops move toward transparent edges with radial position. Each spray gets independent yaw, pitch and roll from its profile, slot, card index and coordinate parity. One central card folds at FULL. Original offsets, seam placement and embedded root origins are retained. The stationary bark backing, diagonal seam cover and continuous FAR bark join retain their original footprint. They would open seams if shrunk individually.
* FULL_MULTIPLIER and MEDIUM_MULTIPLIER are 1.5 for paired sprays. FULL uses two cards on one corner, two per core and three per optional spray. MEDIUM uses three per normal pair and splits one ordinary central fold into two cards. FAR uses one per ordinary slot. Counts vary with branches, contacts and snow. An ordinary full block with four pairs, two folded cores and two optional folds has 12 cards. Tripling that would require at least 72 double-sided quads versus 32 originally, above the 44.8 limit. The test keeps the old block's two windings per flat card.
* Panel cache uses a long. Bits 0–4 profile, 5–9 slot, 10–13 texture, 14–19 wall or join mask, 20–25 light, 26 flat, 27–31 exposure, 32 coordinate parity, 33–34 layout (legacy 0, FULL 1, MEDIUM 2, FAR 3). The lower word is zero extended. Each immutable shape owns a bounded concurrent cache of up to 16,384 entries per species.
* WindShader, ContactField and atlas assets are unchanged. In both wind runs the 74 moving sprites occupied 74 of 256 rectangle entries, packed into 45 of 128 ivec4 slots. The 10 crowns remain outside the moving set. Cropping changes the UV locations sampled by the existing flex function, so local sway can differ.
* FoliageConfig.java and FoliageScreen.java in both main and Fabric, plus en_us.json and th_th.json, expose the switch. The meshCheck config adapter and MeshChecks.java check the legacy CRC32 2442765793 over 30,720 ordered sample meshes including all vertex words and quad metadata, deterministic rebuilds, adjacent orientations, roots, bounds, UV aspect and counts. The checksum guards the sampled stream. It cannot prove equality for every world. The original headless Oak fixture still has 13,186 sky pixels and 12 large gaps. With smaller cards it has 11,962 and 18. Gradle check and build passed.
* tools/MeasureOak.java adds 4 and 8 block lags, --species and --forest. Each measured view has a before and after camera match. The timed scenes include three distinct 10 × 6 Oak panels from below, three angles on a row of ten species and three positions in a seeded forest of 304 trees. The extra three close-ups are visual checks only.

### Mean quads per exposed block

5,120 cases per LOD across ten species with neighbour masks 0–62, no log, wall or snow, default sliders. Counts include both windings.

| LOD | Original | Small | Change |
|---|---:|---:|---:|
| FULL | 30.4766 | 41.4141 | +35.89% |
| MEDIUM | 24.0000 | 30.2004 | +25.84% |
| FAR | 12.0000 | 12.0000 | 0% |

## Measurements

Mean ± sample standard deviation across three positions. Wind denotes the built-in wind and still denotes the disabled control. Each position used a 36 tick sample after settling, a single screenshot and a separate geometry inventory. FPS is the reciprocal of mean frame interval. P95 is the 95th percentile frame interval in ms. GPU ms uses OpenGL timestamps around the render tick. Quads are the inventory of leaf models in the scene at their selected LOD, including enclosed blocks, before frustum testing. The forest inventory contained 17,685 blocks. The high frame rates reflect short uncapped runs in a flat world. CPU scheduling and startup load vary between launches, so FPS differences alone do not establish a speedup.

Sky uses the existing blue pixel threshold. Gaps are four-connected regions of at least 100 pixels including cropped regions. The species mask rejects pink pixels with red above blue by more than eight. Pale bark and petals can still register as sky. The 592 × 356 panel crop uses 59.27 pixels per block. Correlations are Pearson coefficients over overlapping sky masks averaged across available axes. The eight-block panel lag uses horizontal only. The 920 × 60 species row and 920 × 300 forest crop include surrounding sky. They use approximate reference depths of 10.2 and 7 blocks. Lags taller than the crop use horizontal only. Species spacing and tree silhouettes strongly affect these numbers. Only the underside panels give a calibrated grid comparison.

| Scene | Wind | Style | Sky % | Gaps 100+ | rho 0.5 | rho 1 | rho 2 | rho 4 | rho 8 |
|---|---|---|---|---|---|---|---|---|---|
| panel | wind | old | 4.58 ± 0.29 | 14.67 ± 0.58 | 0.0036 ± 0.0052 | 0.0256 ± 0.0084 | 0.0198 ± 0.0029 | 0.0235 ± 0.0102 | 0.0133 ± 0.0203 |
| panel | wind | new | 5.47 ± 0.83 | 22.00 ± 4.00 | 0.0112 ± 0.0095 | 0.0134 ± 0.0180 | 0.0022 ± 0.0066 | 0.0307 ± 0.0054 | 0.0117 ± 0.0372 |
| panel | still | old | 4.55 ± 0.29 | 15.00 ± 1.00 | 0.0027 ± 0.0038 | 0.0238 ± 0.0093 | 0.0184 ± 0.0019 | 0.0242 ± 0.0102 | 0.0165 ± 0.0290 |
| panel | still | new | 5.41 ± 0.78 | 21.67 ± 4.04 | 0.0106 ± 0.0094 | 0.0124 ± 0.0189 | 0.0020 ± 0.0060 | 0.0282 ± 0.0080 | 0.0078 ± 0.0311 |
| species | wind | old | 73.48 ± 2.38 | 1.00 ± 0.00 | 0.2316 ± 0.0424 | -0.0456 ± 0.0163 | 0.4427 ± 0.0125 | 0.3261 ± 0.0892 | 0.2068 ± 0.1717 |
| species | wind | new | 73.24 ± 2.76 | 1.00 ± 0.00 | 0.2353 ± 0.0332 | -0.0353 ± 0.0152 | 0.3916 ± 0.0208 | 0.2545 ± 0.0887 | 0.1610 ± 0.1417 |
| species | still | old | 73.48 ± 2.42 | 1.33 ± 0.58 | 0.2314 ± 0.0415 | -0.0443 ± 0.0151 | 0.4403 ± 0.0138 | 0.3242 ± 0.0874 | 0.2042 ± 0.1730 |
| species | still | new | 73.25 ± 2.82 | 1.00 ± 0.00 | 0.2369 ± 0.0328 | -0.0362 ± 0.0138 | 0.3922 ± 0.0239 | 0.2559 ± 0.0874 | 0.1600 ± 0.1406 |
| forest | wind | old | 53.02 ± 13.58 | 8.67 ± 8.08 | 0.7464 ± 0.0333 | 0.6064 ± 0.0254 | 0.4044 ± 0.0191 | 0.3311 ± 0.2733 | 0.3443 ± 0.3007 |
| forest | wind | new | 52.12 ± 13.91 | 6.33 ± 4.04 | 0.7365 ± 0.0272 | 0.6040 ± 0.0193 | 0.4039 ± 0.0112 | 0.3217 ± 0.2702 | 0.3400 ± 0.2744 |
| forest | still | old | 53.06 ± 13.52 | 8.00 ± 7.81 | 0.7461 ± 0.0338 | 0.6062 ± 0.0259 | 0.4039 ± 0.0191 | 0.3311 ± 0.2731 | 0.3444 ± 0.3003 |
| forest | still | new | 52.13 ± 13.87 | 6.33 ± 4.04 | 0.7364 ± 0.0272 | 0.6038 ± 0.0194 | 0.4036 ± 0.0112 | 0.3212 ± 0.2697 | 0.3396 ± 0.2747 |

| Scene | Wind | Style | FPS | P95 ms | GPU ms | Quads |
|---|---|---|---|---|---|---|
| panel | wind | old | 1676 ± 59 | 1.651 ± 0.319 | 0.068 ± 0.006 | 1829 ± 13 |
| panel | wind | new | 2564 ± 134 | 0.617 ± 0.066 | 0.068 ± 0.003 | 2488 ± 23 |
| panel | still | old | 2690 ± 87 | 0.556 ± 0.018 | 0.069 ± 0.000 | 1829 ± 13 |
| panel | still | new | 2707 ± 346 | 0.614 ± 0.154 | 0.068 ± 0.006 | 2488 ± 23 |
| species | wind | old | 1480 ± 99 | 1.636 ± 0.131 | 0.162 ± 0.001 | 284 ± 0 |
| species | wind | new | 1875 ± 494 | 1.201 ± 0.604 | 0.156 ± 0.008 | 378 ± 0 |
| species | still | old | 1508 ± 619 | 1.417 ± 0.599 | 0.161 ± 0.009 | 284 ± 0 |
| species | still | new | 2579 ± 70 | 0.543 ± 0.024 | 0.147 ± 0.001 | 378 ± 0 |
| forest | wind | old | 1353 ± 13 | 1.881 ± 0.031 | 0.343 ± 0.010 | 426815 ± 8344 |
| forest | wind | new | 910 ± 29 | 2.338 ± 0.072 | 0.388 ± 0.013 | 530283 ± 13445 |
| forest | still | old | 962 ± 19 | 2.325 ± 0.099 | 0.347 ± 0.011 | 426815 ± 8344 |
| forest | still | new | 1879 ± 75 | 0.890 ± 0.114 | 0.378 ± 0.012 | 530283 ± 13445 |


## Verdict

Keep the experiment off by default. Flowering Azalea still shows rectangular edges and cropped flowers in close-up. Oak has a visible central fold and some cherry twigs appear disconnected. The panel has lower mean one and two block correlation with and without wind. Half and four block correlation increased. Sky and large gaps increased on the panel. The forest silhouettes vary too much by viewpoint to establish a reduction in visible sheets.

Forest GPU time rose about 13% with wind and 9% with motion disabled. With wind, forest FPS fell from 1353 to 910 and P95 rose from 1.881 to 2.338 ms. FPS moved the other way with motion disabled. Panel P95 also increased slightly in the still run. These are short separate sessions with no shader pack. Treat the FPS deltas as observations, not a causal estimate for a modpack.
