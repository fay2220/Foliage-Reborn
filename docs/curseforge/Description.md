<div style="text-align:center"><h1>🌿 FOLIAGE REBORN 🌿</h1><p><strong>Fuller canopies. Moving leaves. A forest worth walking through.</strong></p><p><img src="https://img.shields.io/badge/Version-1.5.0-e8b5cc?style=for-the-badge" alt="Version 1.5.0"> <img src="https://img.shields.io/badge/Loaders-Forge%20%7C%20NeoForge-e58b42?style=for-the-badge" alt="Forge and NeoForge"> <img src="https://img.shields.io/badge/Side-Client_Only-4caf50?style=for-the-badge" alt="Client Only"> <img src="https://img.shields.io/badge/Modpacks-Welcome-8bc34a?style=for-the-badge" alt="Modpacks Welcome"></p><p><strong>Biomes O’ Plenty support in v1.5.0 for Minecraft Java 1.20.1 on Forge</strong></p><p>Other Forge and NeoForge builds are available separately. Check the Minecraft version and loader on each file.</p><p>Fabric v1.2.2 is available separately for Minecraft 1.20.1 and 1.21.1.</p></div>

***

**Foliage Reborn** gives trees fuller, layered canopies with hanging clusters, uneven edges, and overlapping leaves. Walk beneath an oak, brush past a hedge, or look up through cherry branches. The foliage has more depth while keeping Minecraft’s familiar pixel-art style.

<span style="color:#e03e2d"><strong>Recommended with shaders</strong></span>

> 🍃 **A little more life in every canopy.**
>
> Leaf tips sway in the wind, react to passing players and animals, and settle back after contact.

✨ **Shaders are optional.** The screenshots below use shaders for lighting and atmosphere.

## 🍁 Biomes O’ Plenty Compatibility

**21 Biomes O’ Plenty leaf types** get layered foliage in **Foliage Reborn v1.5.0 for Minecraft 1.20.1 on Forge**. Install Biomes O’ Plenty alongside the matching Foliage Reborn JAR and the supported leaves are detected automatically. Biomes O’ Plenty is optional for vanilla foliage.

| | Supported leaf types |
| --- | --- |
| **1–7** | Origin, Flowering Oak, Cypress, Snowblossom, Rainbow Birch, Fir, Pine |
| **8–14** | Red Maple, Orange Maple, Yellow Maple, Redwood, Mahogany, Jacaranda, Palm |
| **15–21** | Willow (including mossy leaves), Dead, Magic, Umbran, Hellbark, Empyreal, Null |

Each BOP type has **five foliage textures and three branch textures**. BOP leaves use regular-sized sprays and share the wind, rain drip, and contact settings. With a shader pack active, the pack controls wind.

- **Toggle individual types** in **Mods → Foliage Reborn → Config → BOP**. Use **Next** or **Previous** to browse the list.
- **All BOP foliage** switches the whole group back to the original BOP models and remembers your individual choices.
- **Branch chance** in **Config → Canopy** controls the share of enabled leaf blocks that show an extra twig. It applies to both vanilla and BOP leaves, from **0% to 100%**, with a **20% default**.

Tested with **Biomes O’ Plenty 19.0.0.96** on **Forge 47.4.29**. The integration skips unavailable leaf types individually. Thanks to **Forstride** for permission to use BOP leaf and bark references for this compatibility work.

## 📸 A Walk Through the Canopy

<div style="text-align:center"><p><img src="https://media.forgecdn.net/attachments/description/null/description_2a5eca5a-9ed1-4987-a6d5-b432d37c1b5d.jpeg" alt="Foliage Reborn in-game canopy screenshot" width="100%"></p><p><img src="https://media.forgecdn.net/attachments/description/null/description_328fb960-34b0-4363-8454-b8d5ebc8bf04.jpeg" alt="Foliage Reborn in-game forest screenshot" width="100%"></p></div>


## 🎛️ Settings

On **Forge or NeoForge**, open **Mods → Foliage Reborn → Config**. You can also assign **Foliage Reborn settings** under **Options → Controls → Key Binds → Miscellaneous**.

### 🍃 Canopy

<p>Adjust the shape of enabled foliage. <strong>Small cards</strong> applies to vanilla foliage. <strong>Cherry branches</strong> affects Cherry only.</p><table><thead><tr><th>Setting</th><th>Default · Range</th><th>What it changes</th></tr></thead><tbody><tr><td><strong>Small cards</strong></td><td>Off · On/Off</td><td>Switches to smaller sprays using the full leaf artwork at about 60% of the original width and length. Adds more sprays nearby, but can still leave more gaps. Uses more geometry at close and medium distances. Turn it off for the original foliage. Available in Forge and NeoForge v1.3.0.</td></tr><tr><td><strong>Density</strong></td><td>100% · 0–120%</td><td>Changes the chance of extra decorative sprays at close range. Lower values reduce optional foliage. At 0%, the main clusters, corner coverage, and trunk joins remain.</td></tr><tr><td><strong>Clustering</strong></td><td>100% · 50–150%</td><td>Higher values pull outer sprays toward each block’s center. Lower values spread them outward. This changes their spacing and the gaps between them.</td></tr><tr><td><strong>Spray size</strong></td><td>100% · 75–120%</td><td>Scales outer sprays uniformly. Larger sprays overlap more. Smaller sprays expose more space between clusters.</td></tr><tr><td><strong>Rotation</strong></td><td>0° · −180–180°</td><td>Turns outer sprays around the vertical axis. Changes their overall direction without increasing random variation.</td></tr><tr><td><strong>Tilt</strong></td><td>0° · −30–30°</td><td>Positive values lower the outer tips. Negative values raise them.</td></tr><tr><td><strong>Cherry branches</strong></td><td>65% · 0–100%</td><td>Changes how often eligible outer Cherry sprays use visible bark and fewer blossoms. This setting is independent of Branch chance.</td></tr><tr><td><strong>Branch chance</strong> (Forge 1.20.1 v1.5.0)</td><td>20% · 0–100%</td><td>Controls the chance that each enabled vanilla or BOP leaf block uses one of three extra twig textures. At 0%, these twigs are off. At 20%, about one block in five gets one. At 100%, each block gets one twig texture. The separate Cherry branches setting can still show bark.</td></tr></tbody></table>

### 🌬️ Motion

<p>Contact movement, built-in wind, and rain drips have separate controls.</p><table><thead><tr><th>Setting</th><th>Default · Range</th><th>What it changes</th></tr></thead><tbody><tr><td><strong>Players</strong></td><td>On · On/Off</td><td>Leaves react to nearby moving players, including you. Spectators are ignored.</td></tr><tr><td><strong>Mobs</strong></td><td>On · On/Off</td><td>Leaves react to nearby moving mobs, including animals.</td></tr><tr><td><strong>Bend</strong></td><td>100% · 0–200%</td><td>Controls how far leaves bend after contact. At 0%, contact movement stops.</td></tr><tr><td><strong>Reach</strong></td><td>90% · 25–150%</td><td>Extends contact detection beyond the entity’s body. 100% equals one extra block.</td></tr><tr><td><strong>Recovery</strong></td><td>12 ticks · 3–40 ticks</td><td>Controls how long leaves take to settle after contact. At 20 ticks per second, the default is about 0.6 seconds.</td></tr><tr><td><strong>Tracking</strong></td><td>16 blocks · 4–32 blocks</td><td>Limits how far from the camera the mod checks for moving entities. Lower values restrict the effect to a smaller area.</td></tr><tr><td><strong>Wind</strong></td><td>On · On/Off</td><td>Enables built-in leaf sway independently of contact movement. An active shader pack controls its own wind.</td></tr><tr><td><strong>Weather</strong></td><td>On · On/Off</td><td>Makes built-in wind stronger during rain and thunderstorms. Does not control rain droplets.</td></tr><tr><td><strong>Wind strength</strong></td><td>100% · 0–200%</td><td>Controls the amount of built-in sway. At 0%, built-in wind movement stops.</td></tr><tr><td><strong>Wind range</strong></td><td>96 blocks · 16–160 blocks</td><td>Sets the distance where built-in wind stops. Movement fades as it approaches this distance.</td></tr><tr><td><strong>Rain drips</strong></td><td>On · On/Off</td><td>Toggles droplets during rain and for about 10 seconds afterward. Works independently of wind.</td></tr></tbody></table>

### 🌳 Leaf types

Each of the ten vanilla leaf types has its own **On/Off** switch, enabled by default. Turn a type off to restore its original game or resource pack model.

### 💾 Apply your changes

*   **Done** applies and saves your settings. Changing canopy shape or enabled leaf types rebuilds visible foliage and may briefly pause rendering.
*   **Cancel** discards edits made in the menu.
*   **Defaults** resets all settings pages. Choose **Done** to save the reset.

To edit settings outside the game, close Minecraft and open `config/foliagereborn-client.toml` in your Forge or NeoForge profile.

**Fabric v1.2.2** uses **F8** and saves settings in `config/foliagereborn.properties`. **Small cards** is available on Forge and NeoForge starting with v1.3.0.

***

## ❓ Before You Head Into the Woods

**How does it affect performance?**

Detailed foliage adds rendering work. Distance-based detail reduces geometry farther away, and the settings let you reduce optional foliage. Results depend on your hardware, render distance, and shaders.

**Does it change leaf behavior?**

The mod changes visuals. Vanilla collision, drops, and block behavior remain in place.

**Can I use it on a server?**

The mod runs on your client and does not require a server installation. Live multiplayer and Realms compatibility have not yet been verified.

**Does it work with resource packs?**

Resource packs may change the surrounding textures and lighting. Packs that replace foliage assets can affect the result, so compatibility depends on the pack.

**Can I include it in my modpack?**

Yes! Feel free to include Foliage Reborn in CurseForge modpacks. Please link back to this project.


<div style="text-align:center"><hr><p><strong>🌿 Take the scenic route. 🌸</strong></p><p>Thanks for trying Foliage Reborn.</p></div>
