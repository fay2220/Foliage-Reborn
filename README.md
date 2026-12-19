# Foliage Reborn

**v0.10.0 · Minecraft Java Edition 1.20.1 · Forge · Client-side**

Foliage Reborn gives eight kinds of trees fuller, layered leaves in Minecraft’s pixel-art style. Sprays overlap at the edges of the canopy, mangrove leaves hang over the roots, and cherry branches carry blossoms in several shades of pink.

![Mixed forest in Foliage Reborn 0.9.0 with Bliss shaders](docs/images/forest-0.9.0.png)

*Shown with Bliss shaders. Shaders are optional.*

## How to install

1. Set up Minecraft Java Edition **1.20.1** with **Java 17** and **Forge 47.4.20** (tested).
2. Close Minecraft. Put `foliage-reborn-forge-1.20.1-0.10.0.jar` in your profile’s `mods` folder. If you’re updating, remove the older Foliage Reborn JAR first.
3. Launch that Forge profile and open any world. Foliage Reborn applies automatically to existing trees and leaf blocks you place yourself.

## Try it in your world

Try placing **oak, birch, spruce, jungle, acacia, dark oak, mangrove, and cherry** leaves side by side in Creative mode. Oak mixes six leaf textures and the other seven tree types each use five. Nearby trees show more detail than distant ones. Azalea and flowering azalea keep their usual appearance.

The mod changes only what you see. Leaf blocks behave and drop items as usual. No extra mods or resource packs are required.

## Brush past the leaves

Walk along a hedge or lead an animal past it. The outer leaves bend as you brush against them and settle back in about 0.6 seconds by default. The effect also follows other players. Spectators leave the foliage still.

Open **Mods → Foliage Reborn → Config**. To open the same menu while playing, assign **Foliage Reborn settings** under **Options → Controls → Key Binds → Miscellaneous**. The shortcut starts unbound.

- Toggle **Players** and **Mobs** separately. **Bend** controls how far the tips move. **Reach** extends the effect beyond the body, with 100% equal to one block.
- **Recovery** sets how long the movement lasts in ticks, with 20 ticks per second. **Tracking** limits how far from the camera the mod looks for movement.
- Choose **Done** to apply and save. **Cancel** discards edits. To restore the original settings, choose **Defaults** and then **Done**.

You can also close the game and edit `config/foliagereborn-client.toml` in your Forge profile after the first launch. The file lists each setting and its range under `[interaction]` and `[wind]`.

## Wind and weather

Watch the tips of a sunlit branch on a clear day, then look again during a storm. With shader packs off, the leaves sway in groups, moving more in rain and most during thunderstorms. The wood stays still. Motion fades with distance and in deep shade.

The built-in wind works on Forge and with Embeddium 0.3.31. Adjust its strength, range and weather response in the menu. Turn **Wind** off to see contact movement on its own.

An active shader pack controls its own wind. Leaf contact was tested with Bliss on Oculus 1.8.0 and Embeddium 0.3.31. Other packs may behave differently. For troubleshooting, the legacy Java argument `-Dfoliagereborn.disableWind=true` disables both motion effects from this mod on restart.
