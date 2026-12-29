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
