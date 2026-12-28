## v1.3.0 — Choose Your Leaf Size

Changes since v1.2.2 for Forge and NeoForge on Minecraft 1.20.1 and 1.21.1.

### New

- Switch between regular and smaller leaf sprays for all ten leaf types in **Config → Canopy → Small cards**. Regular leaves are the default.
- Select **Done** to save and apply the change in your current world. Both styles come in the same JAR.
- Explore the leaf models, textures and settings in the interactive Thai guide linked in the README.

### Improved

- Small cards scale down the full spray texture, keeping leaf tips and blossoms intact.
- Smaller sprays vary in size and angle. Nearby trees use additional sprays to help cover gaps.

### Performance

- Small cards can leave larger gaps in the canopy. In geometry tests, they used about 36% more quads up close and 26% more at medium distance. Distant foliage used the same number of quads.
- Keep Small cards off for the original appearance and lower geometry cost.
