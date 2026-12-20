# Project history and design handoff

## Goal

Foliage Reborn is a Minecraft Java client-side mod for Forge and NeoForge with a separate Fabric build that replaces cubic leaf models with full, layered foliage. The user wants all vanilla tree leaf types eventually. Minecraft pixel art must remain recognizable while the silhouette reads as a natural canopy from below, beside the trunk, and close up.

## Design conversation

1. The user first described foliage inspired by KJ Foliage's responsive grass. They requested context-aware geometry, wind and weather response, player and mob interaction, shader compatibility, and unchanged gameplay.
2. The reference environment is Minecraft 1.20.1 Forge with Embeddium and Oculus. Bliss, Photon and Eclipse were named as target shader packs. Iris and Sodium target other loader combinations and are future ports if needed.
3. The initial plan used baked models in the terrain pipeline to let the renderer handle lighting and shader passes. Custom chunk meshing and independent instancing were considered and deferred because they complicate compatibility.
4. Oak Canopy v0.1.0 added small folded leaves and twigs to the original cube. The user rejected the look because the cube dominated the silhouette and the sprouts looked disconnected.
5. The user provided Rainbow Foliage reference images showing soft, continuous, pixel-art canopies. They explicitly requested changing the entire block appearance.
6. v0.2.0 replaced the original cube surfaces with overlapping folded foliage. The user said they liked it. The project was renamed Foliage Reborn and the ID and asset namespace became foliagereborn. This approved visual baseline is important for future work.
7. The user requested an English README for GitHub and wants to continue development with Codex locally. This handoff preserves the context that a README alone cannot convey.

## Current implementation

ClientModels wraps oak, birch, spruce, jungle, acacia, dark oak, mangrove, cherry, azalea and flowering azalea block models during atlas baking. Each species has its own required sprite pair, optional outer sprays, baked-model identity map and SprigMeshes cache. If either sprite is missing, the affected species keeps its original models. LeafModel delegates to LeafGeometry, which checks the six direct neighbors for walls, leaves and logs. A single log contact can trigger up to four additional checks for air around the log. SprigMeshes selects the geometry during chunk rebuild. Each corner has 32 profiles. Other slots retain 16. The atlas-local cache uses the slot, profile, sprite choice, six wall bits, four shade bands and a flat-panel flag. It holds up to 16,384 panels per species. Optional canopy lighting adds at most nine horizontal exposure cases. Primary log pairs ignore wall bits. Secondary log pairs reuse the wall field for up to 16 perpendicular clearance patterns per direction. No coordinates enter the mesh keys.

At full detail, exposed leaves normally retain four paired corner sprays and two center folds. Four-block value noise varies the optional fringe and the probability of omitting a decoration from 10% to 20%. Enclosed leaves retain only the two center folds. Logs and snow reserve decoration slots first. If more than two are needed they replace corner slots in order. No block exceeds eight folds or 32 quads. Rendering uses cutout-mipped terrain, eleven 64 × 64 sprites for cherry, nine for oak and eight for each remaining species. Ordinary green sprays keep block tint. Mixed bark sprites, both azaleas and cherry use authored colors.

The default lighting uses the v0.5.2 blend of 48% block-local radial direction and 52% up. The height gradient and 3.5% shading per pair of leaf neighbors remain in place. Random brightness jitter stays within ±2.5%. Vanilla corner AO is disabled because it extrapolates outside the block. In v0.5.4 the optional canopy normal field estimates the open side from the horizontal imbalance of neighboring leaves and logs. It is a local approximation. Shader packs may reinterpret vertex normals.

## After v1.2.2, compatibility preparation

The shared leaf catalog separates vanilla styles from optional aliases. No external mod is required. Forge and NeoForge coalesce config file notifications for five client ticks. Done still applies immediately. Only actual shape or leaf toggle changes trigger a terrain refresh. The rain hook filters the vanilla dripping water call inside LeavesBlock. The adaptive motion lookup and diagnostic messages are documented in [development notes](DEVELOPMENT.md).

The new orthographic Oak fixture uses unchanged v1.2.2 SprigMeshes and cutouts. It recorded 13,186 sky pixels out of 210,752 (6.2566%), one-block correlations of 0.065141 and 0.063823, and 12 large gaps. This is a CPU regression reference. The older in-game measurements below use a different projection.

## v1.2.2, paired corner sprays

The Oak prototype is now the default for ordinary corner sprays on all ten leaf types at full and medium detail. Each spray uses two offset square cards with opposite yaw and pitch, four quads including back faces. Cherry can use a second texture from the same blossom group. Branch variants, log contacts, snow supports and distant flat panels keep their dedicated geometry.

## v1.2.1, lighter branch variants

Each block rolls once against 20% using its coordinates and species. The second draw picks one of three equally likely variants with replacement. A selected block keeps both center folds, log attachments and snow support. The sparse and medium variants retain 50% and 75% of their usual optional spray probability respectively. The leafy variant keeps its normal decoration rate. Generate the assets with `java tools/GenerateSprays.java --additions`. The numeric texture IDs preserve resource pack paths from 1.2.0. The generator now stops after complete leaf clusters so the suffixes no longer describe measured bark percentages.

The 100 × 100 grid per species yielded 20,033 branch blocks across 100,000 positions (6,751 sparse, 6,545 medium, 6,737 leafy). The test detected 1,371 adjacent pairs along X with the same branch. All three LODs agreed and the maximum stayed within 32 quads. The 30 sprites have 8,619 visible leaf or blossom pixels in total compared with 11,928 in 1.2.0, excluding bark and transparency. Other sprites are byte-identical.

## v1.2.0, azaleas, mixed branches and per-species controls

Forge and NeoForge share the rain switch and ten leaf switches. The leaf model delegates to the original model when disabled, including face quads, render layers and ambient occlusion. Applying a species change refreshes terrain and clears the sampled wet canopy. Disabling rain also clears existing drops. Disabled species follow the original game or pack behavior. Fabric remains on its separate 1.0.1 UI and registry.

Run `java tools/GenerateSprays.java --additions` to reproduce the ten azalea sprays and thirty mixed branches. Bark colors match vanilla log sides, including oak for azaleas. A position and species hash selects a single existing spray on 10% of blocks, with equal chances for 80%, 50% or 20% bark by opaque pixel count. The other pixels include leaves and flowers. The widened four-bit texture field keeps branch variants separate in the existing bounded panel cache. The original cherry branch slider stays independent.

The Forge 1.20.1 test sampled 100 × 100 positions at y=65 for each species and compared full, medium and far detail. Of 100,000 blocks, 10,075 used a mixed branch (3,417, 3,284 and 3,374 by descending bark fraction). All three detail levels agreed. In a separate control scene, place azalea, oak and flowering azalea side by side and start rain. Disable oak and rain drips, apply, check the original oak faces and zero active drops, then toggle oak and cancel. Finally restore defaults. This passed on Forge and NeoForge 1.20.1 and 1.21.1, including a Forge 1.20.1 run with Embeddium, Oculus and Bliss Stable.

## v1.1.0, rain dripping from leaf tips

Forge and NeoForge share RainDrips and LeafDrop on 1.20.1 and 1.21.1. Fabric remains on its separate 1.0.1 implementation. The client checks 16 loaded columns per tick within ten blocks of the camera. It follows up to 16 contiguous dry leaf blocks from the rain-exposed surface to air below the stack, then samples opaque points on the bottom model using its baked UVs. The sampled tip follows the static mesh. Shader vertex displacement can shift the displayed tip. Only nearby columns seen during rain retain water, and the chance of a drop decreases over 200 unpaused client ticks. Drops already falling finish normally.

For a repeatable check, use a flat plains world with persistent oak at x=-6..6, z=-4..4, y=-57..-56, stone at y=-53 over x=3..6, and a log under the center. View from (0.5, -60, 5.25) looking north. Start rain, clear it, and count from the client weather transition. On Forge 47.4.29 with Embeddium 0.3.31 and Oculus 1.8.0, the test recorded 314 drops with Bliss Stable, 305 with Photon v1.4 and 321 with Eclipse Unstable. All origins were below the bottom layer and outside the roof and log columns. Forge 52.1.0, NeoForge 47.1.106 and NeoForge 21.1.247 passed the same scene without shader packs.

A separate Forge 47.4.29 run without shaders used a 21 × 21 canopy four blocks deep with alternating columns of all eight species. All species emitted drops. The peak was 40 active drops and two new drops per tick. These checks measure particle limits, not frame time.

## v1.0.0, canopy controls, cherry branches and Forge 1.21.1

The user selected full feature ports one version at a time, starting with 1.21.1. Each build declares one exact Minecraft target. Both share the terrain model, motion code and client settings. ClientPlatform handles model registration, partial ticks and background rendering. UVs interpolate between atlas bounds explicitly to account for the different units used by the two game versions.

Cherry selects from four full and three sparse outer sprites with a default 65% chance of a sparse pair. The eighth sprite is the crown. The three new cutouts use the bark palette sampled from vanilla cherry logs. A 3-bit texture field still fits the seven outer sprites and the crown. The canopy page controls optional density, clustering, size, rotation, tilt and cherry branch share. Applying a shape change replaces each species cache before a terrain refresh. The default settings preserve the previous geometry on other species.

A dedicated test mod placed a five by three canopy two blocks deep over a cherry log in a flat world. Tests covered stock Forge 47.4.20 and Bliss with Oculus on 1.20.1, and stock Forge 52.1.0 on 1.21.1. Captures included the canopy, the menu, changed settings and restored defaults. On 1.21.1 the terrain program reported three active contact samples while walking. Third-party shaders on 1.21.1 and live multiplayer remain unverified.

## Phases 7 and 9, contact and settings in v0.10.0

The user selected nearby player and mob response and a Forge client file with an in-game menu. Geometry, sprite masks, biome tint, log joins and LOD are unchanged. Once per client tick, ClientContacts samples the movement and dimensions of nearby players and mobs. Spectators, tiny movements and jumps over two blocks per tick are excluded. ContactField holds eight recent samples total, favors nearer motion and releases old samples with a smooth decay. Coordinates stay in doubles until the camera position has been subtracted. At the default settings the radius extends 0.9 blocks past the body and movement expires in 12 ticks. Contact is a proximity effect on the rendered tips. It has no line-of-sight, collision, server or pathfinding component.

The cutout vertex shader reads a fixed-size uniform array and uses the existing atlas lookup to isolate outer sprites. No geometry is rebuilt for motion. On Oculus 1.8.0 the optional mixins check for compatible decoded vertices in both terrain cutout and shadow sources. They add contact to both together in memory. Built-in wind stays off on this path. Other shader packs and versions need individual checks. The legacy disableWind system property skips all motion hooks.

The Forge CLIENT spec generates `config/foliagereborn-client.toml`. The menu stages edits until Done and writes the two sections together to avoid overlapping Forge file watcher reloads. Optional key binding and UI strings are available in English and Thai. The numeric `checkContacts` task runs alongside `checkLod`.

### Verification on Forge 47.4.20

The release JAR ran in three isolated single-player profiles with a separate test harness. In a fixed 1080 × 660 view of six oak blocks, the harness supplied movement for an invisible pig and a remote player. With wind off, a 480 × 410 crop at (300, 80) changed by more than 12 in at least one RGB channel on 18,345 pixels for the pig and 17,239 for the player on Forge. Embeddium 0.3.31 with Oculus 1.8.0 and shaders off gave 17,897 and 16,778. Both returned to the exact resting image after release and with the corresponding switch off. A separate walk with the local player also produced live samples.

With Bliss active, the three hooked pack programs reported one contact during either simulated pass and zero after recovery or with the appropriate switch off. The pack animates independently, so the pixel comparison above excludes Bliss. The test also reloaded resources and opened the Thai menu with a temporary key binding. Done, Cancel and Defaults were exercised. A cold start with players off, recovery 21 and reach 125 read back those values. Editing the file while playing did not reliably refresh values. Use the menu for live changes. Live multiplayer, other shader packs and comparative frame times remain untested.

## Phase 6, wind and weather in v0.9.0

The user prioritized wind and weather ahead of the remaining species. v0.9.0 keeps the v0.8.4 geometry, textures, biome tint and LOD decisions. The client adds a vertex displacement to the stock Forge cutout-mipped program and the optional Embeddium 0.3.31 terrain program. Each hook recognizes the expected position calculation and leaves unfamiliar sources alone. The mixins target Forge 1.20.1 with both named and SRG method names. Recheck these hooks on any port.

The atlas bake indexes 33 outer sprites in a bounded 128-entry table. The shader checks the actual UV bounds and leaves the crown textures used for log contacts, drapes and snow stationary. Both windings and both halves of a fold evaluate the same field. The local sprite height controls flex. A program receives the atlas table once and again after a reload. Camera offset, partial game time, rain and thunder are uniforms. The spatial and temporal periods are 256 blocks and 1,200 ticks. Sky light attenuates the wind, which fades from 48 to 96 blocks. Wind requires no mesh rebuild, extra geometry, server messages or new libraries.

The mod adds no wave to the Bliss terrain or shadow programs. With Bliss enabled, its own waving settings govern both passes, including the extent of any weather response. The test confirmed that the stock wind binding was inactive with Bliss. No frame-by-frame shadow alignment measurement was made. Other shader packs remain unverified. Use `-Dfoliagereborn.disableWind=true` to skip the mod's shader changes.

### Weather and forest checks

Use the Phase 3 test forest below. Start each run at (10.5, −59.5, −35.5) before moving to the elevated and ground cameras. The stored camera position on world load can otherwise change section detail through hysteresis. The matched path produced 426,928 quads for 17,685 leaf blocks in the measurement volume at the elevated camera on all three builds. These are model counts before frustum culling. Each row below represents one run on the same Forge, Embeddium, Oculus and Bliss stack. FPS is 1,000 divided by the mean frame interval in milliseconds.

| Version | Elevated FPS | Ground FPS | Elevated median GPU ms | Ground median GPU ms |
|---|---:|---:|---:|---:|
| 0.8.3 | 172.7 | 224.5 | 2.491 | 2.376 |
| 0.8.4 | 215.0 | 223.0 | 2.485 | 2.370 |
| 0.9.0 | 347.2 | 370.9 | 2.507 | 2.385 |

The frame intervals varied substantially while the median GPU times were similar. These short runs do not establish a speedup or predict FPS in a full modpack. The exposed bark outline and log end at the foreground spruce remain visible. No geometry fix was attempted in the wind release.

In v0.8.4 the forest test also looked up at pitch −90° from Y −59.95 at (X, Z) = (−30.5, −27.5), (−36.5, −54.5) and (42.5, −43.5). The columns directly overhead contained one, two and three leaf blocks. In the central 400 × 400 crop the daylight sky mask measured 23.22%, 28.23% and 18.63%. Each view includes gaps between trees. The three camera locations differ and cannot isolate the effect of layer count. No fourth unobstructed position with four layers was found in the search area.

Capture the foreground spruce from (−0.4, −54.8, −1.1), yaw 138°, pitch 26° at 1080 × 660. A temporary test client drove clear, rainy and thunderstorm weather, then reloaded resources. A separate control repeated the same tick sequence after reload with rain and thunder levels set only during terrain rendering. This separates movement from falling rain, though a few residual particles were visible in the first frames. Run `java tools/MeasureWind.java` with 15 PNGs in chronological order, four ticks apart. Each entry is the mean percentage of pixels that changed between successive frames within the spruce crop. It does not measure physical displacement.

| Shader packs off | Clear | Rain | Thunder | Bark control |
|---|---:|---:|---:|---:|
| Forge | 10.74% | 22.09% | 32.33% | 0.00% |
| Embeddium with Oculus | 9.75% | 20.65% | 30.91% | 0.00% |

The grass control averaged 0.0031% in clear conditions and zero in rain and thunder. The temporary test client and its weather controls are excluded from the mod.

## Canopy edges and seam coverage in v0.8.4

A second four-block noise sample and per-slot variation select one of four offsets for exposed sprays. A single open axis allows up to 0.34 blocks of movement before the root and wall limits. Corners facing two or three open axes pull in and use 93% or 84% of their previous radius. The two core folds, isolated blocks, snow supports and log attachments retain their previous geometry. Moving thin layers also exposed gaps near their edges in the first trials. The final version keeps the v0.8.3 geometry when both vertical faces are open, except on cherry.

Full-detail decorations at vertical joints turn toward an open side and spread along it. Spruce also staggers the height of its outer corner sprays. Existing panel keys use five spare bits for local exposure and offset, or the facing of a seam. The cache still holds at most 16,384 entries per species. These changes require no extra neighbor reads, texture files or quads.

Cherry uses four pink multipliers on exposed clusters. A shader-free color check measured the standard deviation of green/red on pink pixels in a 660 × 280 crop at (160, 220). It rose from 0.0752 to 0.0827 in the high view and from 0.0615 to 0.0703 in the full-tree view. The filter used red ≥ 80, red > 1.15 × green, blue > green and red ≥ blue. The ratio is a rough color check affected by which blossoms are visible.

### Four-position comparison

Use the v0.8.3 panel setup below, adding 0, 47, 94 and 141 to C for both the blocks and the camera. Pass each set of four shader-free PNGs to `java tools/MeasureOak.java --multi` with `--side` for the wall. The 0.5, 1 and 2 block shifts round to 22, 44 and 87 pixels for the wall and 30, 59 and 119 for the overhead panel. Each cell reports the mean and sample standard deviation across four positions. Average both signed Pearson coefficients within each image first. The original spruce side view still measures 0.059054 in v0.8.3.

| View | Renderer | Sky (%) | 0.5 blocks | 1 block | 2 blocks | Gaps ≥ 100 px |
|---|---|---|---|---|---|---|
| Oak side | Rainbow 2.1 | 0.06 ± 0.01 | 0.0003 ± 0.0017 | 0.0023 ± 0.0036 | -0.0006 ± 0.0001 | 0.00 ± 0.00 |
| Oak side | 0.8.3 | 2.53 ± 0.38 | 0.0007 ± 0.0059 | 0.0434 ± 0.0198 | 0.0401 ± 0.0209 | 6.75 ± 1.89 |
| Oak side | 0.8.4 | 1.41 ± 0.30 | -0.0009 ± 0.0022 | 0.0169 ± 0.0082 | 0.0123 ± 0.0021 | 2.25 ± 0.96 |
| Oak overhead | Rainbow 2.1 | 3.55 ± 0.17 | 0.0100 ± 0.0022 | 0.0209 ± 0.0084 | 0.0166 ± 0.0031 | 0.75 ± 0.96 |
| Oak overhead | 0.8.3 | 4.46 ± 0.33 | 0.0033 ± 0.0041 | 0.0289 ± 0.0109 | 0.0310 ± 0.0088 | 11.25 ± 3.30 |
| Oak overhead | 0.8.4 | 4.46 ± 0.33 | 0.0033 ± 0.0041 | 0.0289 ± 0.0109 | 0.0310 ± 0.0088 | 11.25 ± 3.30 |
| Spruce side | Rainbow 2.1 | 0.12 ± 0.01 | -0.0002 ± 0.0019 | 0.0029 ± 0.0050 | 0.0000 ± 0.0014 | 0.00 ± 0.00 |
| Spruce side | 0.8.3 | 2.10 ± 0.20 | 0.0022 ± 0.0032 | 0.0890 ± 0.0459 | 0.0761 ± 0.0329 | 7.50 ± 3.11 |
| Spruce side | 0.8.4 | 0.72 ± 0.09 | 0.0031 ± 0.0056 | 0.0035 ± 0.0051 | 0.0085 ± 0.0083 | 1.00 ± 0.82 |
| Spruce overhead | Rainbow 2.1 | 4.57 ± 0.22 | 0.0059 ± 0.0029 | 0.0193 ± 0.0044 | 0.0114 ± 0.0037 | 1.25 ± 0.50 |
| Spruce overhead | 0.8.3 | 3.31 ± 0.23 | 0.0070 ± 0.0059 | 0.0197 ± 0.0076 | 0.0140 ± 0.0064 | 5.00 ± 1.41 |
| Spruce overhead | 0.8.4 | 3.31 ± 0.23 | 0.0070 ± 0.0059 | 0.0197 ± 0.0076 | 0.0140 ± 0.0064 | 5.00 ± 1.41 |

Rainbow Foliage 2.1 ran separately with Polytone 3.5.26 and the pack's weighted models for oak and spruce. The pack logged errors for optional AFC and TFC models. Its two-layer walls show very little sky. The correlations describe repeated openings at the tested distances. Judge the overall canopy shape separately in the mixed grove and oak views. The side views became denser, especially spruce. Vanilla tree layouts still influence the silhouette.

The isolated Forge clients captured 26 views per build with shaders off and again with Embeddium, Oculus and Bliss, including a return from far detail and a resource reload. A temporary geometry harness checked 73,728 cases per species across three detail levels against v0.8.3. The maximum was 32 quads. These checks do not measure frame time or cache hit rate.

## Breaking up rows in v0.8.3

In v0.8.2 each corner always occupied the same high or low band. Each profile always carried the same texture. Independent position salts now choose the outer cutout, the block's height order and a turn biased toward the open side. Four-block noise shifts the height distribution across nearby blocks. Positions are stable across rebuilds. Core folds, snow, drapes and log anchors keep their old seeds. The original 41 sprites are unchanged.

The first trial improved the view from below but left horizontal gaps in the side view. At full detail, eligible decorations now straddle the boundary between vertically adjacent leaves when overlap is allowed. Their existing skip probabilities and quad budget apply. Guava, bundled with Minecraft, limits each species cache so rare combinations can be evicted. No new installation is required.

For a repeatable comparison, use a flat world with the same camera settings as [the overhead test](#oak-panel-measurement). Set C to 112 for oak or 136 for spruce. For the overhead panel place 10 × 6 leaves at x = C−5 through C+4, y = −31, z = 93 through 98. Look up from (C, −39.12, 96). For the side view place an 18 × 10 wall two blocks deep at x = C−9 through C+8, y = −35 through −26, z = 68 and 69. Stand at (C, −31.62, 78.5) facing north at yaw 180° and pitch 0°. Run `java tools/MeasureOak.java --side` followed by the shader-free side PNGs. The 730 × 276 crop starts at (175, 125) and excludes the outer silhouette and ground. The shift is 44 pixels at the wall midpoint. Omit `--side` for the 59-pixel overhead measurement.

The table compares the same cameras on Forge 47.4.20 without shaders. The mean is the signed average of the two one-block sky-mask correlations. The last column counts connected sky regions of at least 100 pixels.

| View | Mean, v0.8.2 → v0.8.3 | Sky, v0.8.2 → v0.8.3 | Large gaps, v0.8.2 → v0.8.3 |
|---|---|---|---|
| Oak side | 0.07485 → 0.01937 | 2.79% → 2.46% | 8 → 8 |
| Spruce side | 0.11181 → 0.05905 | 2.44% → 2.04% | 5 → 6 |
| Oak overhead | 0.06095 → 0.02567 | 4.99% → 4.72% | 13 → 11 |
| Spruce overhead | 0.04728 → 0.02724 | 3.32% → 3.51% | 3 → 6 |

These fixtures showed less periodic spacing, though spruce had more large openings. The metric measures sky gaps only. The temporary geometry harness matched quad counts against v0.8.2 in 73,728 cases per species, with 32 quads at most. It also checked 23,040 exposed-edge cases per species. In 16,384 open positions per species, all 32 shapes of the first corner appeared with every available sprite for that species. Frame times and memory use in a large modpack remain unmeasured.

## Outer spray variation in v0.8.2

Each species gains three 64 × 64 cutouts with forked, fan-shaped and narrow branching patterns. The original leaf and crown remain required. Missing optional sprites drop out of the selection at atlas bake time. The existing position hash chooses a panel profile. A permutation of the 16 profiles distributes the outer sprites without new cache dimensions. Paired outer cherry clusters use different sprites. Cores, log anchors, snow folds and spruce drapes keep their previous sprites.

The Forge test sampled 256 positions per species on a 16 × 16 grid at y = −40, x = 0…15, z = 50…65 with air on all sides. All 24 new sprites appeared and accounted for 31,818 of 63,152 quads at full detail. The most frequent cherry texture went from 73.2% to 25.2% of cherry quads. The most frequent oak texture went from 45.6% to 23.2%. These proportions count emitted quads, not visible screen area. Reloading resources reproduced the counts.

The temporary geometry harness compared 73,728 cases per species against v0.8.1. Quad counts, local UVs, positions, tint, normals and shading matched using a common test atlas. The sprite changes do not add terrain geometry. No frame-time benchmark was run for this release.

## Log edges and blossom clusters in v0.8.1

The isolated Forge client compared the original vanilla models, v0.8.0 and v0.8.1. For all eight leaf types, the occlusion shape was nonempty but canOcclude was false. Block.shouldRenderFace returned true on all six faces of each log surrounded by leaves. Stone suppressed all six faces. No block properties or culling rules changed.

The previous wall fit could expose a straight line where foliage stopped at the bark. With a single adjacent log and no snow, up to two secondary blades can now curl around the log into air. The path on the leaf side must be air or an overlapping leaf. Existing spruce drapes take priority. The primary attachment, snow and multi-log paths stay in place.

At full and medium detail, each ordinary cherry fold becomes two smaller, independently angled sprays. Each samples a complete square cutout. Far detail keeps a single plane. Oak uses an extra twig sprite on a subset of the outer sprays selected by the existing 16 profiles. Its core, log root and snow sprites are unchanged. A missing twig falls back to the oak spray.

The temporary mesh harness checked 73,728 combinations per species and another 23,040 edge cases per species. It sampled both sides of each overhang across the log boundary to check clearance. The quad count matched v0.8.0 throughout. In the shader-free close view of the cherry test trunk, the share of dark pixels in the 108 × 78 region starting at (490, 307) fell from 71.9% to 19.0% using max(R,G,B) below 70. This is a comparison of one image region, not a measurement of face culling.

## Five more species in v0.8.0

Jungle spreads wide fans with trailing tips. Acacia keeps its sprays close to a shallow umbrella. Dark oak has denser, darker clusters. Mangrove sprays hang at steeper angles. Cherry lifts the upper blossoms and uses a lighter height gradient to preserve the pinks. Each new species has its own pair of original 64 × 64 cutouts and a separate position salt. The cores, contact folds, snow logic and three detail levels share the existing code.

The new species may extend into any supported neighbor with valid sprites. Oak still overlaps only oak. Birch and spruce still overlap only the original three species. At a mixed seam, the new species supplies the overlap without changing the old wall masks.

A temporary Java harness exercised 73,728 combinations per species across all three detail levels. It checked repeatability after mesh recreation, tint, finite positions, log contacts and the 32-quad limit. Oak, birch and spruce matched the v0.7.1 vertex arrays, sprite choices, tint, facing and shading for every comparison using the same test atlas.

The isolated Forge test grove places jungle, acacia, dark oak, mangrove and cherry in that order across the front row. See [the high view with Bliss](images/forest-0.8.0.png). The separate log row at z = 48 has leaves above and beside logs. Each sample above a log used 32 quads near the camera, 20 at z = 150 and 32 on return. On the shader-free client, the five 74 × 63 pixel regions above the logs matched the original close view after returning and after a resource reload. The scene also includes snow layers, stone walls, vines, a hanging propagule and an azalea control. No frame-time benchmark was run for this version.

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

- Check optional leaf IDs and tint behavior against each target registry. Test both with and without the optional mod.
- Give each species a distinct silhouette and texture while maintaining the approved visual density and scale. Preserve azalea flowering appearance.
- Profile longer travel in large modpacks and measure individual section rebuild costs separately from frame time.
- Verify contact and shadows separately on Photon and Eclipse. Preserve single ownership of waving across terrain and shadow passes.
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
