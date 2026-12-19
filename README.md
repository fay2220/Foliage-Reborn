# Foliage Reborn

**v0.9.0 · Minecraft Java Edition 1.20.1 · Forge · Client-side**

Foliage Reborn gives eight kinds of trees fuller, layered leaves in Minecraft’s pixel-art style. Sprays overlap at the edges of the canopy, mangrove leaves hang over the roots, and cherry branches carry blossoms in several shades of pink.

![Mixed forest in Foliage Reborn 0.9.0 with Bliss shaders](docs/images/forest-0.9.0.png)

*Shown with Bliss shaders. Shaders are optional.*

## How to install

1. Set up Minecraft Java Edition **1.20.1** with **Java 17** and **Forge 47.4.20** (tested).
2. Close Minecraft. Put `foliage-reborn-forge-1.20.1-0.9.0.jar` in your profile’s `mods` folder. If you’re updating, remove the older Foliage Reborn JAR first.
3. Launch that Forge profile and open any world. Foliage Reborn applies automatically to existing trees and leaf blocks you place yourself.

## Try it in your world

Try placing **oak, birch, spruce, jungle, acacia, dark oak, mangrove, and cherry** leaves side by side in Creative mode. Oak mixes six leaf textures and the other seven tree types each use five. Nearby trees show more detail than distant ones. Azalea and flowering azalea keep their usual appearance.

The mod changes only what you see. Leaf blocks behave and drop items as usual. No extra mods or resource packs are required.

## Wind and weather

Watch the tips of a sunlit branch on a clear day, then look again during a storm. With shader packs off, the leaves sway in groups, moving more in rain and most during thunderstorms. The wood stays still. Motion fades with distance and in deep shade.

The built-in wind works on Forge and with Embeddium 0.3.31. An active shader pack such as Bliss controls its own waving and shadows. Its weather effects depend on the pack. To turn off the mod’s wind, add `-Dfoliagereborn.disableWind=true` to the Java arguments for your profile and restart the game.
