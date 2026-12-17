# Foliage Reborn development guidance

Read [the project history](docs/PROJECT_HISTORY.md) before changing rendering, assets, or architecture. Read README.md for current usage. Inspect the current code and git diff before editing. Preserve user changes.

## Visual direction

The user approved the v0.2.0 appearance. Preserve the layered, full-block oak canopy, overlapping sprays, pixel-art style and biome tint. Compare the reference screenshots in docs/images with any rendering change. Changes to the oak appearance need an explicit user request or a demonstrated regression. Keep existing behavior when adding new leaf types.

## Scope and implementation

- Target Minecraft Java 1.20.1, Forge 47.x and Java 17. Use Forge 47.4.20 as the tested reference.
- Keep changes client-side and visual-only. Preserve block states, collision, selection, loot and server behavior.
- Follow the existing baked-model terrain rendering approach. Inspect ClientModels, OakModel and SprigMeshes before extending it. Reuse shared geometry where appropriate and keep caches bounded.
- Register additional leaf types deliberately. Preserve resource reloads, biome tint, cutout rendering and neighboring-block checks. Avoid altering unrelated blocks or resource packs.
- Bliss through Oculus and Embeddium is the tested shader setup. Verify both shader-on and shader-off output when rendering changes. Photon and Eclipse remain unverified.
- Treat wind, weather, interaction and LOD as planned features. Implement them when requested and verify performance and shadow consistency.
- Run the Gradle build when possible and report what was actually tested. Visual changes need in-game checks from multiple angles. Never claim a runtime test passed without evidence.
- Keep README and roadmap aligned with implemented features. Do not commit or push unless the user asks.

## Working with the user

The user communicates in Thai. Project documentation and code identifiers use English. Explain meaningful decisions and testing gaps in Thai.
