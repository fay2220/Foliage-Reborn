## v1.5.1 — Leaf Size & Compatibility

- Added Fabric builds for Minecraft 1.20.1 and 1.21.1. Both include the leaf size slider and optional Biomes O' Plenty support with per-species switches and a separate size setting.

- Choose **Canopy → Leaf size** from 50% to 100% in steps of 10. Vanilla trees keep their previous look at 100% (original) and 60% (small). The old Small cards setting migrates to 60%. Preview values below 50% move to 50%.
- On Forge and NeoForge 1.21.1, Biomes O' Plenty follows the global size by default. Turn off **Use global size** to set a separate percentage.
- The **Compatibility** row only shows supported integrations that are available. Updated English and Thai labels show recovery time in seconds and distances in blocks.
- Fixed the NeoForge 1.21.1 build skipping Biomes O' Plenty. It now includes the models and textures for all 21 supported leaf types in BOP 21.1.0.14, plus individual switches.
- Added NeoForge support for Sodium 0.8.15 terrain motion and Iris 1.8.14-beta.1 contact effects with QuietLight Phase 1. The shader pack controls wind when active.
- Smaller leaves let more light through. Nearby foliage can use more geometry. Trunk joins and snow supports keep a minimum size.

## v1.5.0 — Biomes O' Plenty & Branch Chance

Available for Forge on Minecraft **1.20.1, 1.21.1, 1.21.11, 26.2 and 26.3**.

### New

- Added Willow, Dead, Magic, Umbran, Hellbark, Empyreal and Null for a total of 21 supported Biomes O' Plenty leaf types. Each new type has five foliage textures and three branch textures.
- Added **Canopy → Branch chance** with English and Thai tooltips. Choose 0–100% for all enabled vanilla and BOP leaf blocks. The default of 20% keeps existing branch positions.
- Added support for mossy Willow leaves and the distinctive black and magenta Null trunk.
- Added support for the Origin Oak block ID and custom foliage and branch textures for Pink, Magenta and Purple Maple.

### Compatibility

- Existing settings carry over. The separate **Cherry branches** control still adjusts sparse blossom sprays.
- BOP remains optional. Missing or incompatible leaf IDs are skipped individually.
- BOP support covers 21 tree leaf types on 1.20.1 and 1.21.1, and 20 each on 1.21.11, 26.2 and 26.3.

## v1.4.0 — Biomes O' Plenty

Changes since v1.3.0 for **Minecraft 1.20.1 on Forge**.

### New

- Added optional support for 14 Biomes O' Plenty leaf types. The first seven are Origin, Flowering Oak, Cypress, Snowblossom, Rainbow Birch, Fir and Pine.
- Added Red Maple, Orange Maple, Yellow Maple, Redwood, Mahogany, Jacaranda and Palm since the preview.
- Each type has five foliage textures and three branch textures. Each block has a 20% chance of a branch, with all three variations equally likely.
- Use **Config → BOP** to switch individual types or the whole group on and off. Your choices carry over between pages.

### Compatibility

- BOP leaves use regular sprays and share the wind, rain drip and contact settings. **Small cards** applies to vanilla leaves only.
- Missing or renamed leaves are skipped individually. Replace the preview or previous Forge 1.20.1 JAR with this one.

## v1.3.0 — Choose Your Leaf Size

Changes since v1.2.2 for Forge and NeoForge.

### New

- Added Forge builds for Minecraft 1.21.11, 26.2 and 26.3. Choose the JAR for your exact game version.

- Switch between regular and smaller leaf sprays for all ten leaf types in **Config → Canopy → Small cards**. Regular leaves are the default.
- Select **Done** to save and apply the change in your current world. Both styles come in the same JAR.
- Explore the leaf models, textures and settings in the interactive Thai guide linked in the README.

### Improved

- Small cards scale down the full spray texture, keeping leaf tips and blossoms intact.
- Smaller sprays vary in size and angle. Nearby trees use additional sprays to help cover gaps.

### Performance

- Small cards can leave larger gaps in the canopy. In geometry tests, they used about 36% more quads up close and 26% more at medium distance. Distant foliage used the same number of quads.
- Keep Small cards off for the original appearance and lower geometry cost.
