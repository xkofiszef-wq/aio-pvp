<p align="center"><img src="docs/hero.webp" alt="Kerf Client, one Fabric mod for PvP: movable HUD, combat tools and a cleaner view, all in one menu. For Minecraft 1.21.11, 26.1.2, 26.2, 26.3 and 26.4."></p>

# Kerf Client

All-in-one client mod for PvP and quality of life on Fabric. It adds a movable HUD, combat tools and visual tweaks, and keeps them in one menu instead of a dozen separate mods.

Client side only. It works on any server and in singleplayer.

**[Download the newest version](https://github.com/xkofiszef-wq/aio-pvp/releases)** and pick the jar for your Minecraft version. The [Klin launcher](https://github.com/xkofiszef-wq/klin-releases) can also install it and keep it up to date.

![Over 100 modules, one menu. The same menu shown in its four themes: Lagoon, Cocoa, Cream and Graphite.](docs/menu.webp)

![Drag the HUD where you like. The HUD editor with the list of elements to drag onto the screen.](docs/hud.webp)

![The same fight with Low Fire off and on: without it tall flames cover the bottom of the screen, with it they stay low and faint.](docs/low-fire.webp)

![See why you won the fight. A Fight Report card with hits, damage, combo, distance and crits.](docs/fight.webp)

![What is brewing, and for how long. WAILA shows a brewing stand with its potion, time left and fuel.](docs/waila.webp)

## Requirements

- Minecraft 1.21.11, 26.1.2, 26.2, 26.3 or 26.4. Each version has its own jar, so download the one that matches your game.
- Fabric Loader 0.15 or newer
- Fabric API
- Java 21 for Minecraft 1.21.11, Java 25 for 26.x
- Mod Menu (optional, adds a config button to the mod list)

Works with Sodium, Iris, ImmediatelyFast and many other popular mods. See [Compatibility](#compatibility) for the tested list and the known notes.

## Installation

1. Install Fabric Loader for your Minecraft version.
2. Put Fabric API and `kerf-client-<version>+<minecraft version>.jar` (for example `kerf-client-1.0.92+1.21.11.jar`) into your `mods` folder.
3. Start the game.

## How to use

Press Right Shift to open the menu. You can change this key in Options > Controls or in the menu under Personalization > Settings.

There are two menus: the new one (default) and the classic one. Switch between them in Settings with the "Menu" option. The new menu shows the modules as tiles; a click opens the settings of a module with a live preview. It has four themes (Lagoon, Cocoa, Cream, Graphite) and three icon styles (3D, 2D color, 2D without color). With "Module list" in Settings set to "Side list", the modules stay in a list beside the settings.

The rest of this section describes the classic menu. It is one window. The sidebar on the left has three sections: Features (All, HUD, Combat, Visuals, Items, Misc), Tools (Party, Waypoints, HUD Editor) and Personalization (Profiles, Settings). The top bar shows the page title and the search field, which finds features by name, description or setting.

Features show as tiles or as a list (switch at the right of the filter chips). Click a tile to open its settings; click its name bar or right-click it to turn it on or off. The chips filter by favorites or enabled features and change the sort order. Click the star on a tile to add it to your favorites; favorites always come first.

A feature's page shows a live preview and each setting in its own card, with "Restore defaults" at the bottom. Party, Waypoints, Sounds, the crosshair editor and the color picker open as pages in the same window; the arrow in the top bar (or Esc) goes back.

Click "HUD Editor" to move HUD elements. Drag an element to place it, drag a corner to resize it, use the mouse wheel to scale it and right-click to reset it. Arrow keys move it by one pixel, G shows a grid and S toggles snapping.

Settings holds the menu theme (Acrylic by default, other presets or your own accent color), the menu scale (Auto or 100-600%, independent of the game's GUI scale), the smooth font (Poppins in menus, Montserrat for Cyrillic; the HUD keeps the pixel font), the module view, the language, the menu key, "Run the first setup again" and a reset of all settings.

The menu and the HUD come in 12 languages: English, Polski, Deutsch, Español, Français, Português (Brasil), Italiano, Čeština, Русский, Українська, Türkçe and 简体中文. A text that has no translation yet is shown in English.

The first time you open the menu, a short setup asks for the language, the look, the features you want and your keys. Every choice works right away, and you can skip it.

### Profiles

Personalization > Profiles keeps sets of all mod settings: enabled features, their settings, Command Keys binds and HUD positions. The active profile saves your changes by itself; loading another profile first saves the current one. "Copy code" puts a short `AIO1-...` code in your clipboard that only holds what differs from the defaults; a friend pastes it with "Import code". No server is involved. Waypoints, party data, notes and your language are not part of a profile, and Freelook and Instant Hit are never turned on from someone else's code.

Modules that do something on a key (Freelook, Zoom, Stopwatch, Markers, Waypoints, Party, Lock Items) have that key in their settings; it is the same key as in Options > Controls. Modules are switched on and off only in the menu.

### Commands

- `/fightreport` opens the card of your last fight.
- `/calc <expression>` is a chat calculator, for example `/calc 2+2*3`. It supports `+ - * / % ^`, brackets, `sqrt()` and `pi`. Nothing is sent to the server.

## Features

### HUD

| Module | What it does |
|---|---|
| Armor HUD | Your armor and its durability next to the hotbar, with a sound when a piece gets low. |
| Item Preview | Counters of chosen inventory items (totems, gapples, pearls...) next to the hotbar. |
| Potion Status | Active effects with time left, in place of the vanilla corner icons. Vertical or horizontal. |
| Key Overlay | Keys bound to each hotbar slot. |
| Coordinates | X / Y / Z with colored axes, in one line or stacked. |
| Locator Bar | Player heads on the locator bar with an outline in their color, names and the direction you face. The "On XP bar" option keeps the experience bar and draws the icons on it. |
| FPS, Ping, CPS, Day, Clock | Small info labels. |
| Reach Display | Distance to the target on your last hit, from your eyes to its hitbox (the way the server measures it). Misses don't count. It hides a few seconds after the hit. |
| Sprint/Sneak Status | Shows `[Sprint (Toggled)]`, `[Sneak]` and similar, useful with Toggle Sprint. |
| Lag Detector | Warns when the server stops sending packets, so you know a miss was lag. |
| Direction | Compass strip with the direction you face and the heading in degrees. |
| Elytra Pitch, Bow Pitch | Your pitch angle while gliding or drawing a bow. |
| Saturation | Gold outline on the hunger bar for saturation. Holding food blinks what it would add. Follows the shape of your resource pack's icons. |
| Media Player | What is playing in Spotify or the browser, with the cover, play/pause and skip buttons and a progress bar with the time. Open the chat to click them; a click on the bar moves the song. There is also a one-line version. Windows only. |
| HUD Tweaker | Position and scale of the title, actionbar, scoreboard, bossbar and the Tab player list, and an option to lift the hotbar off the bottom edge. |
| WAILA | A panel about the block or creature you look at: its name and mod, how far you have broken it, crop growth, health, speed and jump of horses, villager level. In singleplayer also what a brewing stand or furnace is making and the time left; most servers don't send that to the client. |
| Notes | Notes pinned to the screen: a "Notes" heading with the note text and its tasks below (ticked ones are crossed out). Pin a note in the party menu, Notes tab. You can write notes without a party too: those are personal (only you see them) and are saved for good; notes made while in a party are shared with it. |
| Party List | Heads and names of your party members on screen, the leader in gold and offline members dimmed. |

Armor HUD, Item Preview and Potion Status have three styles: plain, Vanilla GUI (always the original Minecraft textures) and Resourcepack GUI (textures from your resource pack).

### Combat

| Module | What it does |
|---|---|
| Crosshair Indicator | Crosshair that changes color on a target, or your own pixel crosshair drawn in a built-in editor. |
| Combat Hitboxes | Custom F3+B hitboxes with separate colors for your target, players and mobs. |
| Hit Color | Color, opacity and fade of the red hit flash. |
| Player Health Indicators | Hearts or a heart count by player names, only for players within a set distance (32 blocks by default). Optionally over mobs and invisible players in armor too, never through walls. Hearts over invisible players are off by default: many servers ban for it. |
| Fight Report | After a fight with a player, a chat message and a card with hits landed, damage dealt in hearts, longest combo, average distance, opponent totems and your armor wear. Keeps a history of recent fights. |
| Damage Calculator | Damage of one hit and hits to kill: weapon, sharpness up to 500, strength, crits, opponent armor, protection per piece, resistance, absorption and saturation healing. |
| Cooldown Fix | Keeps the attack indicator in sync with the server (MC-218570). |
| Instant Hit | Shows hits before the server confirms them. See the note below. |

### Modules off on some servers

Some servers ban for modules that are fine elsewhere. On the servers below the mod keeps those modules off for as long as you play there and says why in the menu; your settings come back when you leave. The list comes from the published rules of each server, read on 2026-12-29, and from our reading of them where they are general. Rules change, so check them yourself. A server joined by a bare IP address is not recognized.

| Server | Off there |
|---|---|
| CubeClash | Freelook, Player Health Indicators, Waypoints, Markers, Block Auto Clicker, Combat Hitboxes, Chest Quick Move, Instant Hit |
| DonutSMP | Player Health Indicators, Block Auto Clicker, Chest Quick Move, Instant Hit, No Jump Delay |
| Hoplite | Freelook, Player Health Indicators, Block Auto Clicker, Enemy Info, Chest Quick Move, Instant Hit, No Jump Delay |
| Hypixel | Freelook, Player Health Indicators, Enemy Info, Block Auto Clicker, Reach Display, Waypoints, Markers, Instant Hit, No Jump Delay |
| MCC Island | Freelook, Enemy Info, Block Auto Clicker, Instant Hit, No Jump Delay |
| PvP Land | Player Health Indicators, Enemy Info, Block Auto Clicker, Fast XP, Chest Quick Move, Instant Hit, No Jump Delay |
| PikaNetwork | Block Auto Clicker, Clear Glass, Instant Hit, No Jump Delay |
| ManaCube | Player Health Indicators, Enemy Info, Block Auto Clicker, Chest Quick Move, Instant Hit, No Jump Delay |
| Revex.pl | Freelook, Enemy Info, Block Auto Clicker, Fast XP, Chest Quick Move, Highlight Shulker Projectiles, Instant Hit, No Jump Delay, hearts over invisible players |
| McWariaty.pl | Enemy Info, Block Auto Clicker, Fast XP, Instant Hit, No Jump Delay |
| Anarchia.gg | Enemy Info, Block Auto Clicker, Instant Hit, No Jump Delay |
| PykMC.pl | Block Auto Clicker, Instant Hit, No Jump Delay |
| RealCraft | Block Auto Clicker, Auto Reconnect, Block Outline, Clear View, Instant Hit, No Jump Delay |
| Crafted.pl | Player Health Indicators, Enemy Info, Chest Quick Move, Instant Hit, No Jump Delay |

### Visuals

| Module | What it does |
|---|---|
| Clear View | Removes the pumpkin and spyglass overlays, the dark screen inside blocks, water and lava fog, bobbers hooked on you, and your own particles (food, potion effects, your thrown potions, totem). Particles of other players stay. |
| Fullbright | Brightness above the vanilla limit. |
| Block Outline | Color and style of the block highlight (lines, whole block or visible side). |
| Nametags | White name text and a custom background. |
| Low Fire | Lower, fainter fire overlay. |
| No Potion Particles, No Explosion Particles | Hides those particles. |
| Name in 3rd Person | Your own name above your head in third person. |
| No Camera Shake | Turns off view bobbing for the camera but keeps the hand swing. |
| No Jump Delay (risky) | Hold space to jump again the moment you land, with no pause between jumps. Banned on some servers, so it needs the warning window and stays on until the game restarts, like Instant Hit. |
| Motion Blur | Blurs the picture along the camera's motion, per pixel (from the depth buffer and the previous frame), with a strength slider. Your hand and the held item stay sharp. Only camera motion counts: a player walking past a still camera is not blurred. Off with VulkanMod. |
| Freelook | Look around your player while holding a key, like Perspective Mod. See the note below. |
| Zoom | Zoom on a key (C by default, hold or toggle). Mouse wheel changes the zoom, with a starting zoom, smooth or instant transition, a cinematic camera option and lower mouse sensitivity while zoomed. |
| Highlight Shulker Projectiles | Shulker bullets glow in a color you pick and show through walls. |
| Remove Elder Guardian Effect | Hides the Elder Guardian screen animation. Mining fatigue stays, the server applies it. |
| Breeding Timer | Above animals in love mode, counts down the love time and the cooldown before the next breeding. The server doesn't send these timers, so it is an estimate from the moment you saw the hearts. |

### Texture

A "Texture" card in Visuals: Hide Foliage (grass, flowers, optionally leaves), Clear Glass (glass is invisible but still solid), Custom Fishing Line (color and thickness) and Custom Health, Hunger and XP Color (hearts, hunger icons, the XP bar and the level number of your resource pack in your color; poisoned, withered and frozen hearts stay).

### Survival

A "Survival" card in the menu with small modules inside.

| Module | What it does |
|---|---|
| Lock Items | Locked items can't be dropped or moved (moving is optional). Hover a slot and press L (changeable in the module) to lock it, with a colored frame around it; with another key than L it also locks the item in your hand. Locks follow the slot or the item type, your choice. |
| Anti Break Tools | Blocks mining, hitting and using a tool when it has the chosen number of uses left (1 by default). |
| Anti Amethyst Mining | You can't break budding amethyst. |
| Anti Strip Log | An axe won't strip a log. Hold Shift to strip anyway. |
| Death Counter | HUD: how many times you died in this world or on this server. Saved between sessions. |
| Tools Stats | HUD: durability of the tool in hand and blocks mined with it (kills for swords, mace and trident), counted per game session. |
| Inventory Viewer | HUD: your inventory on screen, in vanilla style or on a colored background. |

### Items

| Module | What it does |
|---|---|
| View Model | Position and scale of items in the main hand and offhand. |
| Shield | Shield animation fixes (MC-238293, block delay) and the shield's position and scale. |
| 1.7 Animations | 1.7 style sword block while blocking with a shield, and no item dip after a hit. |
| Totem Tweaks | Size of the totem pop animation. |
| Boat Item View | Items in hand, such as maps, stay visible while rowing. |
| Fast XP | Throws XP bottles faster while holding use. |
| Invisible Hand | See-through first person hand while you are invisible. |

### Misc

| Module | What it does |
|---|---|
| Command Keys | Bind a key or mouse button to a command (`/spawn`) or a chat message. |
| More Chat History | Keeps more chat messages than vanilla's 100. |
| Chat Tweaks | Time next to each chat message (14:05, with seconds or 12-hour), repeated messages merged into one line with a counter (x2, x3...), and messages with your name or your own words highlighted with a colored bar and a sound. Off by default. |
| No Sign GUI | Placed signs don't open the edit screen. |
| Waypoints | Save places with a name, color and icon, with a key or /waypoint; a beam, name and distance show in the world, also far away and underground. The eye button in the list hides a single waypoint. In a party, the share button sends a waypoint to everyone; it stays on the server where it was shared and shows "(party)" next to its name. |
| Markers | Middle mouse button places a marker where you look (block icon, distance, coordinates); people in your client-side party see it too (`/mparty invite`). |
| Party (beta) | Client-side party (one for all servers, or a separate one on every server) that anyone can invite to and only the leader can remove members from, a party menu (heads, kick), shared markers, shared waypoints and member coordinates enabled by vote. Everything goes through the party server of the mod; it never writes to the chat of the Minecraft server. You can invite friends who are online. Members' heads show on screen where they are, with distance and name; heads of far members move smoothly between position updates. The menu has three tabs: Members, Notes (shared notes with bold, underline, colours and tasks to tick off; the author and the leader can edit or delete a note) and Screenshots (see below). A party is temporary by default; by vote it becomes permanent, which keeps it for every member even when everyone leaves the game, and it comes back by itself when you meet again. On networks with several servers (like Hypixel lobbies and games) the party stays when members are on different servers, and the menu shows which server each member is on instead of coordinates. |
| Party Vote | The vote window of the party (place it in the HUD Editor). It drops in from the top with one bounce, can play a sound and can use the vanilla look. Its settings are in the Party module. |
| Sounds | Change the volume of any sound by name (0-200%), with search and a hint to turn on subtitles. |
| Optimization | FPS options, see [Performance](#performance). An option another mod already handles is locked with the reason shown. |

The mod also fixes MC-263293 without a setting: toggle sprint and toggle sneak stay on after you respawn.

## Performance

The Optimization module (Misc) has these options. All are off by default.

| Option | What it does |
|---|---|
| Entity Culling | Players, mobs and items hidden behind full blocks are not drawn. |
| Fog Occlusion | Chunks past the end of the fog (under water, in lava, in the Nether) are not built or drawn. |
| No Error Context (restart) | OpenGL context without error checking. A little faster, but makes crashes harder to trace. |
| Animate Only Visible Textures (beta) | Animated textures (water, lava, magma, fire...) are sent to the GPU only if a visible chunk uses them. Helps most with 128x and bigger resource packs. |
| HUD Caching | The HUD is drawn into a texture at most 20 times per second; the other frames only show that texture. Markers and party heads still update every frame. |

### Measured FPS

How the numbers were made:

- **Hardware:** AMD Ryzen 5 PRO 4650G, NVIDIA GeForce RTX 3050 (driver 621.01), 16 GB RAM, Windows 11 Pro.
- **Game:** Minecraft 1.21.11, Java 21, Fabric Loader 0.20.1, Fabric API 0.141.6, Kerf Client 1.0.52. Window 1920x1080, render distance 12, VSync off, no FPS limit.
- **Scene:** a normal world with the fixed seed `aio-pvp-bench`, at the world spawn, flying in creative and looking the same way every time. Under the player there is a hidden cave with a lava floor, magma blocks and 120 zombies (all out of sight), and 12 pigs stand in front of the player. The Kerf Client HUD elements are on. The second scene is the same spot inside a 25x8x25 block of water.
- **Method:** the test runs inside the game (Fabric client gametest) and reads the time of every frame from the game's own frame log (the F3 frame graph). Each setting is measured for 6 seconds, in 6 rounds after one warm-up round. The order changes every round, so every setting is measured first, second and so on once. The table shows the median of the 6 rounds; "1% low" is the FPS at the slowest 1% of frames. "Rounds" is the lowest and highest round, to show how much the numbers move by themselves. A rare round where the test framework slowed the game to 20 FPS does not change the median.
- **Two runs:** Kerf Client alone, and Kerf Client with Sodium 0.8.14, Lithium 0.21.4, FerriteCore 8.2.0 and ImmediatelyFast 1.14.3. Compare the rows within one table. In this test scene Sodium was not faster than vanilla, so don't compare the two tables with each other.

The numbers move by about 3-5% between rounds on their own, so a change smaller than that is noise.

**Kerf Client alone**

| Surface | Average FPS | vs. all off | 1% low FPS | Rounds |
|---|---|---|---|---|
| All options off | 509 | | 270 | 490-539 |
| Entity Culling | 521 | +2% | 264 | 496-542 |
| Fog Occlusion | 492 | -3% | 254 | 475-520 |
| Animate Only Visible Textures | 494 | -3% | 263 | 20-528 |
| HUD Caching | 510 | 0% | 268 | 495-542 |
| All options on | 537 | +5% | 287 | 498-567 |

| Underwater | Average FPS | vs. all off | 1% low FPS | Rounds |
|---|---|---|---|---|
| All options off | 586 | | 292 | 570-604 |
| Entity Culling | 574 | -2% | 286 | 555-595 |
| Fog Occlusion | 582 | -1% | 298 | 20-596 |
| Animate Only Visible Textures | 593 | +1% | 303 | 558-600 |
| HUD Caching | 623 | +6% | 315 | 605-644 |
| All options on | 682 | +16% | 328 | 622-689 |

**Kerf Client with Sodium, Lithium, FerriteCore and ImmediatelyFast**

Fog Occlusion and Animate Only Visible Textures are locked when Sodium is installed (Sodium has its own versions), so their rows only show the noise.

| Surface | Average FPS | vs. all off | 1% low FPS | Rounds |
|---|---|---|---|---|
| All options off | 434 | | 216 | 382-458 |
| Entity Culling | 439 | +1% | 211 | 20-456 |
| Fog Occlusion (locked) | 422 | -3% | 211 | 400-443 |
| Animate Only Visible Textures (locked) | 425 | -2% | 207 | 412-460 |
| HUD Caching | 473 | +9% | 235 | 435-513 |
| All options on | 499 | +15% | 235 | 480-510 |

| Underwater | Average FPS | vs. all off | 1% low FPS | Rounds |
|---|---|---|---|---|
| All options off | 426 | | 212 | 423-446 |
| Entity Culling | 445 | +4% | 215 | 423-458 |
| Fog Occlusion (locked) | 434 | +2% | 218 | 428-470 |
| Animate Only Visible Textures (locked) | 436 | +2% | 216 | 408-452 |
| HUD Caching | 485 | +14% | 234 | 144-529 |
| All options on | 486 | +14% | 227 | 475-508 |

What this shows:

- **HUD Caching** gives the clearest gain, especially together with Sodium (+9% to +14%). The more HUD elements you have on, the more it saves.
- **All options together** give +5% to +16% here.
- **Entity Culling, Fog Occlusion and Animate Only Visible Textures** alone stay within the noise in this scene. They help in other situations: Entity Culling with many players or mobs behind walls (more than 120 zombies, for example a crowded server spawn), Fog Occlusion in lava, in the Nether or deep under water with a short view range, and Animate Only Visible Textures with 128x and larger resource packs, where every animated texture costs much more.

The benchmark is part of the repository's test code. Run it with `./gradlew :1.21.11:runClientGameTest` and the JVM options `-Daio.bench=true -Dfabric.client.gametest.disableNetworkSynchronizer=true`; the table is written to `versions/1.21.11/build/run/clientGameTest/aio_bench.md`.

## Compatibility

Tested with Fabric Loader 0.20.1: Minecraft 1.21.11 (Fabric API 0.141.6), 26.1.2 (0.155.3), 26.2 (0.161.0) and 26.3 (0.166.2). In each test the game started with the listed mods and with every Kerf Client module turned on. No crash or mixin error came from Kerf Client.

Minecraft 26.4 (Fabric API 0.169.2) has passed the full Kerf Client test with only Fabric API and Mod Menu, on the OpenGL renderer. The new Vulkan renderer of 26.4 has not been tested yet: in the test setup the game crashed on Vulkan (`VK_ERROR_DEVICE_LOST`). If 26.4 crashes for you on Vulkan, switch Graphics API to OpenGL in the video settings. If it crashes before the menu opens, set `preferredGraphicsBackend:"opengl"` in `options.txt` or start the game with the launch argument `--graphicsBackend opengl`.

Not every mod has a 26.x version yet. Hit Color Plus and Old Combat have none, Exordium and Health Indicators have none for 26.2 and 26.3, and Nametag Tweaks and Crosshair Indicator have none for 26.3.

| Group | Mods |
|---|---|
| Performance | Sodium 0.8.14, Sodium Extra, Reese's Sodium Options, Iris 1.10.8, Lithium, FerriteCore, ImmediatelyFast 1.14.3, Entity Culling, More Culling, Cull Leaves, Exordium, Dynamic FPS, C2ME |
| HUD and interface | Zoomify, AppleSkin, BetterF3, Mouse Tweaks, Xaero's Minimap, Xaero's World Map, Jade, Inventory Profiles Next, Shulker Box Tooltip, Controlling, Continuity, Mod Menu |
| PvP and visuals | Freelook, Perspektive, Gamma Utils, Full Brightness Toggle, Hit Color, Hit Color Plus, Combat Hitbox, Nametag Tweaks, Health Indicators, Dynamic Crosshair, Crosshair Indicator, Toggle Toggle Sprint, Auto Sprint Fix, Old Combat, Not Enough Animations, Particle Rain, Subtle Effects, Debugify |

### Known incompatibilities

These problems come from the other mod, not from Kerf Client:

- **Ok Zoomer** (16.0.0-beta.3 for 1.21.11) crashes the game on start when Minecraft 1.21.11 runs on Java 21. Its mixin config asks for Java 25, so it only starts on Java 25. The 26.x versions of Ok Zoomer work.
- **Perspektive** 1.4.8 crashes on start on Minecraft 26.2 (`NoSuchFieldError` in its own code). It works on 26.3.
- **Iris** 1.11.7 does not load next to Sodium 0.9.3 on Minecraft 26.3: Sodium itself blocks Iris 1.12.0 and older. Until Iris releases a version that works with it, use Iris with an older Sodium.

No other mod in the list above is incompatible with Kerf Client.

### Notes

- **Same feature twice.** Mods that do what a Kerf Client module does (hit color, fullbright, freelook, zoom, nametags, crosshair, toggle sprint) load fine together with Kerf Client, but if both are turned on at the same time they may overwrite each other. Turn the feature on in one of them only.
- **Options locked by other mods.** When another installed mod already does the job, the matching Kerf Client option turns itself off and shows why in the menu:
  - Sodium: Fog Occlusion, No Error Context and Animate Only Visible Textures.
  - Exordium: HUD Caching.
  - Entity Culling (the mod): the Entity Culling option.
- **Sodium and chunk options.** Sodium replaces the vanilla chunk renderer, so the Kerf Client chunk options (Fog Occlusion, Animate Only Visible Textures) have no effect with it. Sodium has its own versions of these.
- **Replay Mod** works on Minecraft 1.21.11, 26.1.2, 26.2 and 26.3. While it records, its "RECORDING" label sits over the top-left corner of the screen, so move Kerf Client elements away from there if they overlap.
- **VulkanMod** 0.6.8 works on Minecraft 1.21.11: the full test passes with it. It replaces the whole renderer, so Animate Only Visible Textures is locked with it and Fog Occlusion likely has no effect. HUD Caching works with it from 1.0.57 (before that the cached HUD was drawn upside down).
- **Seen only in automated tests, not confirmed in normal play:**
  - Xaero's World Map 1.47.2 on Minecraft 26.1.2 and 26.2: the game froze while leaving a world. Xaero's Minimap alone was fine.
  - Sodium 0.9.2 on Minecraft 26.1.2: the game crashed while the test took a screenshot (`Global terrain uniforms have not been updated`). Sodium crashed the same way without the other mods in the test.

  No Kerf Client code appeared in either error. If you see the same in normal play, please open an issue with the game log.
- The test checks that the game starts and runs with the mods. It does not check every feature of every mod. If you find a problem with a specific mod, please open an issue with the game log.

## Beta features

**Party** (with Party Vote) and **Animate Only Visible Textures** are marked "(beta)" in the menu. They work in our tests, but they are new and have had little use on real servers yet. If something goes wrong, please open an issue with the game log.

## Instant Hit and Freelook

Some servers forbid mods like these. Both open a warning before they turn on, and once enabled they stay on until you restart the game. They are always off when the game starts. Check a server's rules before joining with them.

## Party screenshots and catbox.moe

A screenshot is too big for a party message, so the Screenshots tab of the party menu uploads it to catbox.moe, a free image host without an account. The mod scales the image down to at most 1920 px, saves it as PNG and uploads it only when you click Send. The party only gets the short file code; the others download the image when they open it in the menu. Anyone who knows the link can see an uploaded screenshot, and the screen says so before you send. Nothing else is uploaded.

## Media Player and PowerShell

Java cannot read the Windows media controls, so the Media Player module uses a small PowerShell script. The module is off by default, and the script only runs while the module is enabled on Windows.

What happens when you turn it on:

1. The mod copies the script from the jar to `config/aio_pvp/media/media.ps1`. The full source is in this repository at [src/main/resources/assets/aio_pvp/media/media.ps1](src/main/resources/assets/aio_pvp/media/media.ps1).
2. It starts `powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -WindowStyle Hidden -File media.ps1`. `-ExecutionPolicy Bypass` lets this one script run on systems that block unsigned scripts by default, and it changes no system setting. `-WindowStyle Hidden` keeps a console window from popping up over the game.
3. Every 0.5 seconds the script reads the current media session from Windows (`GlobalSystemMediaTransportControlsSessionManager`): title, artist, app name, position, length and play state. It prints them as one line of JSON, which the mod reads from the script's output.
4. When the track changes, it saves the cover as a 64x64 PNG to `config/aio_pvp/media/art.png`.
5. The play/pause, next and previous buttons write a single word (`toggle`, `next` or `prev`) to `config/aio_pvp/media/command.txt`. The script reads it and sends that command to the media session.

The script stops when you turn the module off or when the game closes (it checks the game's process ID). If it crashes right after starting three times in a row, the mod stops starting it until the next game launch. It reads nothing else from your computer and sends nothing over the network.

## Building from source

The GUI library [Kerf Libs](https://github.com/xkofiszef-wq/kerf-libs) is a git submodule in `kerf-libs/`, so clone with `git clone --recursive` (or run `git submodule update --init` in an existing clone). The build copies its code into `src/kerflibs` (not in git), so change the library in `kerf-libs/`. The Kerf Client jar carries Kerf Libs inside it.

```
./gradlew build
```

This builds all five Minecraft versions from one source tree, using [Stonecutter](https://codeberg.org/stonecutter/stonecutter). Each jar is written to `versions/<minecraft version>/build/libs/kerf-client-<version>+<minecraft version>.jar`. Upload that file, not the `-sources` one. To build one version only, run `./gradlew :26.2:build` (or another version). Gradle needs Java 21 and Java 25 installed: 1.21.11 is compiled for Java 21, 26.x for Java 25.

The code in `src/` is written for 1.21.11 with Mojang names. Lines that differ between versions sit in `//? if` comment blocks, and the settings of each version are in `versions/<minecraft version>/gradle.properties`. To edit the code as another version sees it, run `./gradlew "stonecutterSwitchTo26.2"`, and switch back with `./gradlew "stonecutterSwitchTo1.21.11"` before committing. GitHub Actions builds all five on every push.

## License

PolyForm Noncommercial 1.0.0, see [LICENSE](LICENSE): free for personal and other non-commercial use, no commercial use. Versions released before this change stay under MIT. The armor break sound comes from Durability Viewer by Guntram Blohm (MIT), see [LICENSE-DurabilityViewer.txt](src/main/resources/LICENSE-DurabilityViewer.txt).
