# Project history and design handoff

## Goal

Foliage Reborn is a Minecraft Java client-side Forge mod that replaces cubic leaf models with full, layered foliage. The user wants all vanilla tree leaf types eventually. Minecraft pixel art must remain recognizable while the silhouette reads as a natural canopy from below, beside the trunk, and close up.

## Design conversation

1. The user first described foliage inspired by KJ Foliage's responsive grass. They requested context-aware geometry, wind and weather response, player and mob interaction, shader compatibility, and unchanged gameplay.
2. The reference environment is Minecraft 1.20.1 Forge with Embeddium and Oculus. Bliss, Photon and Eclipse were named as target shader packs. Iris and Sodium target other loader combinations and are future ports if needed.
3. The initial plan used baked models in the terrain pipeline to let the renderer handle lighting and shader passes. Custom chunk meshing and independent instancing were considered and deferred because they complicate compatibility.
4. Oak Canopy v0.1.0 added small folded leaves and twigs to the original cube. The user rejected the look because the cube dominated the silhouette and the sprouts looked disconnected.
5. The user provided Rainbow Foliage reference images showing soft, continuous, pixel-art canopies. They explicitly requested changing the entire block appearance.
6. v0.2.0 replaced the original cube surfaces with overlapping folded foliage. The user said they liked it. The project was renamed Foliage Reborn and the ID and asset namespace became foliagereborn. This approved visual baseline is important for future work.
7. The user requested an English README for GitHub and wants to continue development with Codex locally. This handoff preserves the context that a README alone cannot convey.

## Current implementation

ClientModels wraps oak, birch and spruce block models during atlas baking. Each species has its own sprite pair, baked-model identity map and SprigMeshes cache. If either sprite is missing, the affected species keeps its original models. LeafModel (formerly OakModel) checks the six direct neighbors for walls, leaves and logs. Spruce crowns above logs also check clearance as described below. SprigMeshes selects the geometry during chunk rebuild. Each position hash selects one of 16 variants per slot. The atlas-local cache uses the slot, variant, six wall bits, four shade bands and a flat-panel flag. Optional canopy lighting adds at most nine horizontal exposure cases. The primary and secondary log pairs each reuse one wall-independent entry per direction, variant and lighting case. No coordinates enter the mesh keys.

At full detail, exposed leaves normally retain four corner folds and two center folds. Four-block value noise varies the optional fringe and the probability of omitting a decoration from 10% to 20%. Enclosed leaves retain only the two center folds. Logs and snow reserve decoration slots first. If more than two are needed they replace corner slots in order. No block exceeds eight folds or 32 quads. Rendering uses cutout-mipped terrain, two 64 × 64 sprites per species and tint index zero.

The default lighting uses the v0.5.2 blend of 48% block-local radial direction and 52% up. The height gradient and 3.5% shading per pair of leaf neighbors remain in place. Random brightness jitter stays within ±2.5%. Vanilla corner AO is disabled because it extrapolates outside the block. In v0.5.4 the optional canopy normal field estimates the open side from the horizontal imbalance of neighboring leaves and logs. It is a local approximation. Shader packs may reinterpret vertex normals.

## Wider log contacts in v0.7.1

The v0.7.0 root met the bark along a narrow line. It left much of the cut end visible on the foreground spruce at (−4, −56, −5) in the Phase 3 test forest. The requested change applies to the shared face between a supported leaf and a direct neighbor in `minecraft:logs`, including vertical contacts.

On each atlas bake, scan the crown for a wide continuous run with alpha ≥ 128. Fit a square UV region starting on that row. Two double-sided blades start just inside the log near adjacent edges and slope into the leaf. A position-stable quarter turn varies the orientation. With one log and no snow, the spare decoration slot supplies the opposite pair. It samples at least 80% of the crown width to retain irregular tips. Each blade has the same texel scale on both axes and stays within the log's cross section. The attachments keep their shape across all three detail levels.

Compared with v0.7.0 a single contact without snow can cost four more quads at medium or far detail, or at full detail when the old optional spray was skipped. The cap remains 32.

A temporary Java 17 harness used JOML, Minecraft stubs and the shipped crown images. For each species, test 512 positions for each of six log directions with a single log, no snow and no other obstacles. Intersect each attachment with the shared face, discard transparent samples, and project the remaining points onto both axes of the face. Average the occupied fraction of the two 512-bin lines. This measures contact width, not surface area or image opacity.

| Species | Mean width in v0.7.0 | Mean width in v0.7.1 |
|---|---:|---:|
| Oak | 20.11% | 95.72% |
| Birch | 22.69% | 95.69% |
| Spruce | 21.44% | 96.52% |

The same harness checked 73,728 combinations per species across all three detail levels, including walls, multiple logs, snow and repeat bakes. It compared all vertices in 14,580 cases per species without logs against the v0.7.0 source. These matched exactly. The v0.7.0 performance measurements below predate this change.

In the Phase 3 forest, compare the spruce at (−4, −56, −5) from player position (−0.4, −54.8, −1.1), yaw 138°, pitch 26°, time 3200, 1080 × 660. Count brown pixels (R > 1.12G and G > 1.08B) in the diamond |x − 538| / 59 + |y − 299| / 22 ≤ 1 around the exposed end. The count fell from 1,563 to 414 with shaders off and from 1,503 to 522 with Bliss 2.1.1. This is a single-view color estimate. A thin log rim can still show at oblique angles.

The isolated Forge 47.4.20 clients captured 11 matched views or states for both releases, with shaders off and with Embeddium, Oculus and Bliss. The test row places two-high logs at x = 223, 227 and 231, z = 15 with leaves above and to the east. Replace the logs with stone, restore the logs and reload resources. In the shader-free v0.7.1 run, the restored and reloaded images matched the original log row pixel for pixel. The stone control also matched v0.7.0 in the leaf region. Compare Bliss visually because shader animation and temporal effects vary across frames.

## Phase 3, distance-based detail in v0.7.0

The user selected performance and distance LOD for Phase 3. Only the three v0.6.0 species participate. The default is enabled. Set `-Dfoliagereborn.disableLod=true` at startup for full geometry everywhere. The render layer, tint, resource names and original block behavior stay unchanged.

ClientLod samples the camera on the client tick and publishes an immutable 13 × 13 × 13 section grid when the integer camera position moves at least four blocks. It uses squared 3D distances to section centers. On approach, full detail starts at 48 blocks and medium at 80. On departure, full detail lasts through 56 and medium through 88. Outside the grid the detail is always far. The eight-block hysteresis means the same camera position can have different geometry after approaching from opposite directions.

Only loaded sections containing supported leaves are queued for a detail change. Requests coalesce by section, with up to four dirty notifications per tick. The queue and grid reset when the client level changes. A fast move may briefly show the previous detail. The client relies on Forge terrain rebuilds for both the visible geometry and the shadow pass. No geometry is generated on a per-frame animation loop.

Medium detail reuses the original coverage panels without optional decorations. Far detail maps each ordinary sprite across one double-sided square at the mean depth of the two wings. Wall fitting still scales both axes together. Log attachments, spruce rim sprays and snow contact remain folded at every level. The flat geometry uses one extra cache bit. Full and medium share cached folds.

### Measurements

Test scene on Forge 47.4.20 and Java 17, GeForce RTX 4060 Ti, 1080 × 660, VSync off, uncapped, nine-chunk render distance. The shader run used Embeddium 0.3.31, Oculus 1.8.0 and Bliss 2.1.1. A flat world with seed 99 and time 3200 held 110 oak, 112 birch and 82 spruce trees generated by the vanilla tree features. Count all 17,685 leaf blocks in x = −50…66, y = −60…−43, z = −104…−1. Counts describe model output across that volume before view culling. They are separate from frame-time measurements.

The first elevated camera at (8.5, −46.6, 8.5), yaw 180°, pitch 14°, reduced 536,172 quads to 370,060 (31.0%). At (8.5, −52.4, 48.5), pitch 0°, the count fell to 290,244 (45.9%). After moving inside and returning to the elevated camera, the count settled at 413,340. It remained there after a resource reload, with identical shader-free pixels before and after reload. The ground view at (8.5, −57.8, 5.5), pitch −8°, had identical sky masks between versions. Distant silhouettes can differ slightly.

The temporary test client recorded frame start intervals and paired OpenGL timestamps around the Forge render tick. Measurements below are milliseconds, with each cell showing v0.6.0 → v0.7.0. Lower values are faster. Each static sample lasted 90–125 ticks after settling. The control run was repeated after an interrupted session. Results are specific to this world, hardware and camera path.

| Renderer | View | Median frame | P95 frame | Median GPU |
|---|---|---:|---:|---:|
| Forge | Ground | 0.448 → 0.391 | 0.697 → 0.715 | 0.361 → 0.302 |
| Forge | Elevated | 0.451 → 0.387 | 0.693 → 0.639 | 0.368 → 0.287 |
| Forge | Distant | 0.424 → 0.362 | 0.672 → 0.533 | 0.342 → 0.225 |
| Forge | Approach | 0.433 → 0.384 | 0.803 → 0.659 | 0.349 → 0.284 |
| Forge | Retreat | 0.438 → 0.398 | 0.780 → 0.657 | 0.352 → 0.305 |
| Bliss | Ground | 2.670 → 2.447 | 3.381 → 3.148 | 2.514 → 2.303 |
| Bliss | Elevated | 2.845 → 2.515 | 3.572 → 3.234 | 2.660 → 2.364 |
| Bliss | Distant | 2.559 → 2.119 | 3.290 → 2.822 | 2.402 → 1.991 |
| Bliss | Approach | 2.796 → 2.560 | 3.531 → 3.236 | 2.557 → 2.318 |
| Bliss | Retreat | 2.802 → 2.659 | 3.502 → 3.415 | 2.560 → 2.385 |

The moving test advanced the spectator camera by 0.4 blocks per tick for 210 ticks each way at x = 8.5, y = −49.6, yaw 180°, pitch 10°, from z = 48.5 to −35.5 and back. P95 improved during both directions in both setups. The stationary Forge ground view had a slightly higher P95. These samples include the effects of terrain updates during travel, without isolating individual worker times or measuring multiplayer performance.

The Gradle build includes `checkLod` for grid transitions, negative positions and large teleports. An additional temporary Java harness checked each species in 24,576 geometry configurations using the v0.6.0 source, Minecraft stubs and JOML. Full-detail vertex buffers matched. Medium preserved the covered slots. Far panels retained square UVs, wall clearance and reverse windings. The maximum quad count stayed at 32.

## Phase 2, first species in v0.6.0

The user approved the texture and shape of oak in v0.5.4. Keep that version as the immediate oak regression reference alongside the original v0.2.0 style references. Oak uses salt zero, its existing resource paths and its original color correction. Birch lifts spreading fans, with slightly smaller outer folds and trailing leaves. Spruce orients its needle sprays downhill with the stems toward the center. Both new pairs of sprites are original grayscale pixel art. The game supplies a fixed species tint for each through the same index used for biome-colored oak.

Treating different species as walls on both sides created visible seams in a two-row strip. Birch and spruce can now overlap any of the three active species. Oak retains its v0.5.4 bounds even beside the new leaves. Unrelated blocks keep their original models and still constrain the folds. This uses the same six neighbor reads and quad budget.

Spruce can form a cross of leaves above a bare log. When that log is the only wall, check the cell below each adjacent leaf arm, up to four extra reads. An air cell lets the center block replace one corner fold with a downward spray around the log rim. Each spray stays clear of the trunk and within that one neighboring cell below the rim. The four directions use up to 64 additional shapes per lighting case, with no new quads per block.

## Oak attachment and orientation trials

### v0.5.3

The root fold uses the crown sprite. On each bake, scan its base image from the bottom for the first row with alpha ≥ 128 across at least one third of its width. This avoids anchoring on only a few scattered pixels. Fall back to the densest row on sparse artwork. Place the row center on the bark using the actual UV inset and the scaled fold length. The wings stay within the unit face and the ridge points away from the wood. Other folds retain wall clearance. This calculation uses the first frame of the shipped static sprite.

Median distance from the face to the nearest opaque texel center changed from +0.1266 to −0.0427 blocks beside logs (2,048 samples) and +0.0787 to −0.0433 above logs (512 samples). Negative values mean the texel lies inside the wood. No sampled contact missed the face by more than 1/16 block. Temporary tests checked five synthetic padding widths and 15,552 wall, log and snow arrangements per new version. The no-log panel kept its v0.5.2 sky mask.

### v0.5.4

The isolated oak at (−32, −60, −32) used the same five-block trunk and four leaf tiers in each run. Orbit the trunk center at radius 7.5, player Y −58.85, pitch −10°, starting at yaw 180° and advancing 45° per capture. Verify geometry with shaders off and compare appearance separately with Bliss 2.1.1. Each model supplied 858 wing faces on this tree after excluding reverse windings. The 30° to under 60° band contained 0 faces in v0.5.2, 7 in v0.5.3 and 437 in v0.5.4. Across 4,096 isolated leaf positions, the same band rose from 0% to 51.25%. The geometry normal comes from the cross product of the wing edges. The packed lighting normals are a separate measurement.

The new profiles distribute tilt across the 16 variants. Outer wings fold by 25° while the two cores, snow and log contacts keep their old angle. Ordinary outer and core ridges are limited to 1.12 and 1.36 blocks respectively. Each wing still maps half of a square sprite onto a 1:2 rectangle. The maximum relative difference between the two UV scales was below 0.000001 in 24,576 test configurations per build with a normalized sprite stub. Extreme angles can still expose an edge, particularly overhead.

The eight shader-free views gave 334 thin protruding pixels for v0.5.2, 426 for v0.5.3, 731 for v0.5.4 with the shallow fold switch and 153 for v0.5.4 at 25°. Count green-dominant pixels with blue below 155 in x=262–817 and y=64–416. Exclude background fixtures at relative yaw 90° (x ≥ 776) and 180° (x < 354 and y ≥ 384). Close the mask with two cross dilations and two erosions. Count original foliage pixels at least 16 pixels from the region whose Euclidean distance from the background is at least five pixels. This proxy also counts wispy tips and misses internal ridges. These single-tree results do not establish general performance or appearance.

In v0.5.0, a real snow layer directly above oak selects a folded crown whose center reaches the base of the snow. Six variants keep their own foliage below the top of a single layer. Other variants allow tilted ends to emerge. The original snow model alone renders the snow, so adjacent layers still meet and deeper snow covers more of the foliage. This feature does not simulate snowfall or change block behavior.

The v0.5.0 joins could shift toward vertical four-block intersections. Horizontal groups still showed a regular grid of holes from below. The v0.5.1 corner folds replace those joins and remove the diagonal neighbor checks. Each fold uses four quads including the reverse sides. The upper limit is eight folds per block.

The current code targets Forge 1.20.1 and Java 17. The mod preserves original block collision and gameplay. The original v0.2.0 tests covered 64 air masks at 128 positions, zero original cube faces, and overlap between adjacent oak blocks. Visual checks used Forge 47.4.20, Embeddium 0.3.31, Oculus 1.8.0 and Bliss 2.1.2. Those runtime checks preceded the final package rename.

## Visual references

See the approved screenshots in images/bliss.png, images/forge.png and images/underneath.png. The user supplied Rainbow Foliage screenshots earlier in the conversation. Their relevant qualities are a continuous soft canopy, irregular edges, dense pixel-sized leaves and a recognizable Minecraft aesthetic. The supplied project screenshots show the implemented interpretation. Avoid copying another pack's textures.

## Planned work

- Add species-specific foliage for jungle, acacia, dark oak, mangrove, cherry, azalea and flowering azalea. The user also wants all leaf types covered as versions evolve. Inspect the target Minecraft version's actual block registry.
- Give each species a distinct silhouette and texture while maintaining the approved visual density and scale. Preserve azalea flowering appearance.
- Profile longer travel in large modpacks and measure individual section rebuild costs separately from frame time.
- Explore wind and weather animation, with movement stronger at tips and during storms. Add nearby player and mob responses with damped recovery.
- Prevent double waving when shader packs already animate leaves. Terrain and shadow passes must agree. Bliss is the first target. Photon and Eclipse need separate verification.
- Validate multiplayer compatibility and repeat the forest measurements across more hardware and shader packs.

## Technical cautions

The initial blueprint proposed geometry budgets and distances as experiments. Re-evaluate them against the approved full-canopy model. Shader behavior varies with pack versions. Avoid per-frame chunk rebuilding for animation. Check resource reload and neighbor updates at section boundaries. Preserve original selection and collision even where visual foliage extends beyond the block.

## Oak panel measurement

Place persistent oak at x=11–20, y=-31, z=13–18 in a flat world with time fixed at 4800. Capture straight up in spectator mode at (16, -39.12, 16), yaw 180°, pitch -90°, using the default FOV and a 1080 × 660 window with shaders off. The eye is seven blocks from the panel midplane. The vertical projection coefficient is 1.2571725, giving 59.27 pixels per block. Measure the centered 592 × 356 region, including the edges.

`tools/MeasureOak.java` classifies pixels with blue ≥ 155 and blue ≥ green − 8 as visible sky, including clouds and sun. Compute the Pearson correlation of overlapping binary masks shifted by 59 pixels along X and Z separately. Report both axes and their signed mean. The mask assumes this daylight setup. Keep shader captures for visual comparison only.

The first capture in each run produced these results on Forge 47.4.20. Large openings are four-connected sky regions of at least 100 pixels inside the crop, including those touching its border. These values describe one panel at one position.

| Setup | Sky pixels | Sky % | X | Z | Mean | Large openings |
|---|---:|---:|---:|---:|---:|---:|
| v0.5.0 | 13,071 | 6.2021 | 0.22455 | 0.17779 | 0.20117 | 36 |
| Rainbow's Foliage 2.1 with Polytone 1.20-3.5.26 | 6,829 | 3.2403 | 0.00679 | 0.00913 | 0.00796 | 1 |
| v0.5.1 | 6,375 | 3.0249 | 0.03093 | -0.01216 | 0.00938 | 10 |
| Rainbow 2.1 in the v0.5.2 comparison | 6,879 | 3.2640 | 0.00619 | 0.00798 | 0.00709 | 1 |
| v0.5.2 | 5,907 | 2.8028 | 0.03770 | 0.03913 | 0.03841 | 7 |
| v0.5.3 | 5,907 | 2.8028 | 0.03770 | 0.03913 | 0.03841 | 7 |
| v0.5.4 shallow fold control | 7,341 | 3.4832 | 0.03945 | 0.03227 | 0.03586 | 8 |
| v0.5.4 | 8,959 | 4.2510 | 0.04183 | 0.03526 | 0.03854 | 10 |
| v0.6.0 oak | 8,959 | 4.2510 | 0.04183 | 0.03526 | 0.03854 | 10 |
| v0.6.0 birch | 12,305 | 5.8386 | 0.01357 | 0.01901 | 0.01629 | 6 |
| v0.6.0 spruce | 5,812 | 2.7577 | 0.02615 | 0.03173 | 0.02894 | 2 |

The reference pack ran in a separate instance. No pack assets or Polytone dependencies ship in the mod. After replacing a central oak with a log, restoring it and reloading resources, the v0.5.1 sky mask matched the original capture. Check the individual axes as well as the mean, since opposite signs can cancel.

### Oak lighting and attachment in v0.5.2

The v0.5.1 JAR reproduced its earlier panel result. In v0.5.2 the spreading fold centers stay within 0.53 blocks of the block center before wall fitting and depth jitter. This kept a detached-looking tip connected in the trunk and seam views. Large openings decreased from ten to seven. Both axes showed more one-block correlation than v0.5.1, so check coverage again when changing the corner positions.

The test tree uses a log at x=0, z=0. The trunk camera is at (0.5, -60, 5.7), yaw 180°, pitch -16°. For the medium side view use (0.5, -59.8, 10.5), yaw 180°, pitch -13°. In that shader-free capture, measure x=452–623 and y=226–367, keeping pixels with green above red and blue, and blue below 155. All three setups reported biome tint #77AB2F. Mean RGB was (47.0, 58.0, 18.0) for v0.5.1, (34.8, 50.5, 14.4) for v0.5.2 and (28.8, 41.4, 11.2) for Rainbow 2.1. The new foliage remains brighter than the reference in this view.

## Verification

The v0.6.0 geometry harness compared oak against the v0.5.4 source at 24,576 combinations of position, walls, logs and snow. Vertex data, sprite selection, winding and tint matched with the same test atlas. Each species passed the UV, cache repeatability and quad limits, 15,552 log and wall cases, and five synthetic alpha padding checks. The spruce crown check covered all 64 drape shapes across 4,096 position and opening combinations with each fold angle. These checks used temporary Java stubs and JOML.

In-game comparisons used the v0.5.4 and v0.6.0 JARs in isolated Forge 47.4.20 clients. Check the same 17 camera positions with shaders off and with Embeddium 0.3.31, Oculus 1.8.0 and Bliss 2.1.1. The scenes include the three panels, side and overhead views, close and underside views, mixed leaves between stone walls, single snow layers, log contacts and a resource reload. All 28 states of each supported species used the wrapper before and after reloading. Dark oak served as the unwrapped control. The oak sky mask matched exactly in the shader-free panel. RGB values differed at 19 foliage pixels in the 210,752-pixel crop. The oak PNG and model resources matched byte for byte.

The mixed strip runs from x=11 through 20 at y=−57 and −56, z=−18. With the camera at (16, −58, −10), yaw 180° and pitch −7°, count sky pixels in 18 × 85 windows starting at (472, 315) and (642, 315). Between the first v0.6.0 trial and the final build, the oak/birch seam went from 1,336 to 684 sky pixels and birch/spruce from 1,403 to 551. These measurements apply to this view only.

Additional scenes used a mixed stand generated with the vanilla oak, birch and spruce tree features at time 3200, and a spruce cross above a log at (15, −49, 15). Place and remove stone east and south of the log to exercise the rim checks across horizontal and vertical section boundaries. The trees, camera automation and diagnostics belong to the test environment and are excluded from the mod.

For v0.5.2 a temporary Java harness exercised 24,576 combinations of wall masks, positions and snow in each lighting mode. It checked the UV scale on both axes, orthogonal edges, finite coordinates, wall bounds, normals, reverse winding and repeatability across caches. Maximum observed tilt from the nearest horizontal or vertical plane was 29.18° rounded up. The maximum exposed geometry was 32 quads, with eight for an enclosed block. The harness used stubs for Minecraft types and the actual JOML library. These checks do not measure frame time.

The v0.5.0 comparison used the v0.4.0 JAR as the immediate before image and the approved v0.2.0 screenshots as the style reference. Use Forge 47.4.20 with shaders off, then Embeddium 0.3.31, Oculus 1.8.0 and Bliss 2.1.1. The flat test world used seed 99, time 4800 and a 1080 × 660 window. Disable daylight progression and random ticks for repeatable shots.

- Capture the tree at the origin from the side, from below against the sky and at close range. Compare the two-row oak strip at z=3 beside a log and stone. Hiding only the tips in a diagnostic build removed several downward spikes but left narrow edges on folded sprays. Keep the pixel masks intact when comparing the two changes.
- Place persistent oak at x=14–17, y=-49, z=15–16. Place real snow at y=-48, change the depth from one to four to eight layers, remove it, then place two layers. Leave the camera area until the original chunk unloads, return and reload resources. Compare against single layers on grass and planks.
- Check x=15/16 and y=-49/-48 with oak on both sides of the section boundary. Replace one neighbor with a log or stone and restore the oak. Check for leftover geometry and repeatable joins.

Run the included Gradle wrapper with JDK 17. Check the JAR's mod metadata, resource namespace and class paths. Test in an isolated Forge instance, first without shaders and then with the reference shader stack. Inspect isolated leaves, adjacent leaves, trees viewed from below, nearby walls and logs, and dense forests. Document untested cases honestly.
