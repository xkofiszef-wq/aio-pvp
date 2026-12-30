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

## Modules

Over 100 modules. Everything can be turned on or off by itself. Click a category to see its modules.

<details>
<summary><img src="docs/icons/cat_hud.png" width="20" alt=""> <b>HUD</b> (33): Armor, potions, coordinates, FPS, ping, compass, WAILA, music</summary>

| | Module | What it does |
|---|---|---|
| <img src="docs/icons/armor_hud.png" width="24" alt=""> | **Armor HUD** | Your armor and its durability by the hotbar, with a sound when a piece gets low |
| <img src="docs/icons/item_preview.png" width="24" alt=""> | **Item Preview** | Counts the items you pick: totems, gapples, pearls |
| <img src="docs/icons/potion_status.png" width="24" alt=""> | **Potion Status** | Active effects with the time left |
| <img src="docs/icons/key_overlay.png" width="24" alt=""> | **Key Overlay** | The key of each hotbar slot |
| <img src="docs/icons/coordinates.png" width="24" alt=""> | **Coordinates** | X / Y / Z with colored axes |
| <img src="docs/icons/compass.png" width="24" alt=""> | **Direction** | Compass strip with your heading in degrees |
| <img src="docs/icons/locator_bar.png" width="24" alt=""> | **Locator Bar** | Player heads and names on the locator bar, also on the XP bar |
| <img src="docs/icons/fps.png" width="24" alt=""> | **FPS** | Frames per second |
| <img src="docs/icons/ping.png" width="24" alt=""> | **Ping** | Delay to the server |
| <img src="docs/icons/cps.png" width="24" alt=""> | **CPS** | Clicks per second, left and right |
| <img src="docs/icons/combo.png" width="24" alt=""> | **Combo Counter** | Hits you landed in a row without getting hit |
| <img src="docs/icons/reach_display.png" width="24" alt=""> | **Reach Display** | Distance of your last hit, measured the way the server does it |
| <img src="docs/icons/speedometer.png" width="24" alt=""> | **Speedometer** | Your speed in blocks per second |
| <img src="docs/icons/sprint_status.png" width="24" alt=""> | **Sprint/Sneak Status** | Shows whether you sprint or sneak, useful with Toggle Sprint |
| <img src="docs/icons/lag_detector.png" width="24" alt=""> | **Lag Detector** | Warns when the server stops answering |
| <img src="docs/icons/server_address.png" width="24" alt=""> | **Server Address** | The server you play on |
| <img src="docs/icons/day.png" width="24" alt=""> | **Day** | Day number of the world |
| <img src="docs/icons/clock.png" width="24" alt=""> | **Clock** | Time on your computer |
| <img src="docs/icons/stopwatch.png" width="24" alt=""> | **Stopwatch** | Start, stop and reset with keys |
| <img src="docs/icons/sleep_timer.png" width="24" alt=""> | **Sleep Timer** | Minutes until you can sleep in a bed |
| <img src="docs/icons/elytra_pitch.png" width="24" alt=""> | **Elytra Pitch** | Your angle while gliding |
| <img src="docs/icons/bow_pitch.png" width="24" alt=""> | **Bow Pitch** | Your angle while you hold a bow or crossbow |
| <img src="docs/icons/saturation.png" width="24" alt=""> | **Saturation** | Gold outline on the hunger bar, and what the food in your hand would add |
| <img src="docs/icons/media.png" width="24" alt=""> | **Media Player** | The song that is playing, with cover, buttons and progress bar. Windows only |
| <img src="docs/icons/jade.png" width="24" alt=""> | **WAILA** | What you look at: name, mod, health, growth, breaking progress |
| <img src="docs/icons/custom_f3.png" width="24" alt=""> | **Custom F3** | Your own F3 screen, built from blocks in an editor. Not on 26.4 |
| <img src="docs/icons/hud_tweaker.png" width="24" alt=""> | **HUD Tweaker** | Move and scale the title, scoreboard, bossbar and Tab list |
| <img src="docs/icons/party_notes.png" width="24" alt=""> | **Notes** | Your notes and tasks pinned to the screen |
| <img src="docs/icons/party_list.png" width="24" alt=""> | **Party List** | Heads and names of your party |
| <img src="docs/icons/party_vote.png" width="24" alt=""> | **Party Vote** | The vote window of the party |
| <img src="docs/icons/inventory_viewer.png" width="24" alt=""> | **Inventory Viewer** | Your inventory on screen |
| <img src="docs/icons/death_counter.png" width="24" alt=""> | **Death Counter** | Your deaths in this world or on this server |
| <img src="docs/icons/tools_stats.png" width="24" alt=""> | **Tools Stats** | Durability of the tool in hand and blocks mined with it |

</details>

<details>
<summary><img src="docs/icons/cat_combat.png" width="20" alt=""> <b>Combat</b> (12): Hitboxes, crosshair, health, fight report, enemy info</summary>

| | Module | What it does |
|---|---|---|
| <img src="docs/icons/crosshair.png" width="24" alt=""> | **Crosshair Indicator** | Changes color on a target, or draw your own crosshair |
| <img src="docs/icons/hitboxes.png" width="24" alt=""> | **Combat Hitboxes** | F3+B hitboxes with your own colors for target, players and mobs |
| <img src="docs/icons/hit_color.png" width="24" alt=""> | **Hit Color** | Color, opacity and fade of the red hit flash |
| <img src="docs/icons/health.png" width="24" alt=""> | **Player Health Indicators** | Hearts or a heart count by player names, never through walls |
| <img src="docs/icons/enemy_info.png" width="24" alt=""> | **Enemy Info** | Shield ready or disabled, armor wear, golden apple timer, effects and ping of an opponent |
| <img src="docs/icons/nick_alarm.png" width="24" alt=""> | **Nick Alarm** | Red alarm and an arrow when an enemy comes into range |
| <img src="docs/icons/fight_report.png" width="24" alt=""> | **Fight Report** | After a fight: hits, damage, combo, distance and totems, with a history |
| <img src="docs/icons/damage_calc.png" width="24" alt=""> | **Damage Calculator** | Damage of one hit and hits to kill for a weapon and armor |
| <img src="docs/icons/damage_tint.png" width="24" alt=""> | **Damage Tint** | Screen edges turn red at low health |
| <img src="docs/icons/cooldown_fix.png" width="24" alt=""> | **Cooldown Fix** | Keeps the attack indicator in sync with the server (MC-218570) |
| <img src="docs/icons/instant_hit.png" width="24" alt=""> | **Instant Hit** \* | Shows hits before the server confirms them |
| <img src="docs/icons/auto_clicker.png" width="24" alt=""> | **Block Auto Clicker** \* | Places blocks at the CPS you choose while you hold right click |

</details>

<details>
<summary><img src="docs/icons/cat_visuals.png" width="20" alt=""> <b>Visuals</b> (29): Zoom, fullbright, low fire, motion blur, fog, clear glass</summary>

| | Module | What it does |
|---|---|---|
| <img src="docs/icons/zoom.png" width="24" alt=""> | **Zoom** | Zoom on a key, change it with the mouse wheel, smooth or instant |
| <img src="docs/icons/freelook.png" width="24" alt=""> | **Freelook** \* | Look around your player while you hold a key |
| <img src="docs/icons/fullbright.png" width="24" alt=""> | **Fullbright** | Brightness above the vanilla limit |
| <img src="docs/icons/low_fire.png" width="24" alt=""> | **Low Fire** | Lower and fainter fire on the screen |
| <img src="docs/icons/clear_view.png" width="24" alt=""> | **Clear View** | No pumpkin or spyglass overlay, no fog in water and lava, no own particles |
| <img src="docs/icons/hide.png" width="24" alt=""> | **Hide** | Hides arrows, frost, fire on mobs, maps in item frames and other distractions |
| <img src="docs/icons/motion_blur.png" width="24" alt=""> | **Motion Blur** | Blurs the picture when the camera moves; your hand stays sharp |
| <img src="docs/icons/block_outline.png" width="24" alt=""> | **Block Outline** | Color and style of the block highlight |
| <img src="docs/icons/nametags.png" width="24" alt=""> | **Nametags** | White names and your own background |
| <img src="docs/icons/own_name.png" width="24" alt=""> | **Name in 3rd Person** | Your own name above your head |
| <img src="docs/icons/no_camera_shake.png" width="24" alt=""> | **No Camera Shake** | No view bobbing, but the hand still swings |
| <img src="docs/icons/no_jump_delay.png" width="24" alt=""> | **No Jump Delay** \* | Hold space to jump again the moment you land |
| <img src="docs/icons/no_potion_particles.png" width="24" alt=""> | **No Potion Particles** | Hides them |
| <img src="docs/icons/no_explosion_particles.png" width="24" alt=""> | **No Explosion Particles** | Hides them |
| <img src="docs/icons/fog.png" width="24" alt=""> | **Fog Customizer** | Removes the fog at the edge of your view, less fog in the Nether, the End and rain |
| <img src="docs/icons/time_weather.png" width="24" alt=""> | **Time & Weather** | Fixed time and weather, only on your screen |
| <img src="docs/icons/world_color.png" width="24" alt=""> | **World Color** | From black and white to more vivid colors |
| <img src="docs/icons/light_overlay.png" width="24" alt=""> | **Light Overlay** | Marks blocks where mobs can spawn |
| <img src="docs/icons/tnt_timer.png" width="24" alt=""> | **TNT Timer** | Seconds left above lit TNT |
| <img src="docs/icons/inventory_blur.png" width="24" alt=""> | **Inventory Blur** | Blurs the world behind your inventory and chests |
| <img src="docs/icons/hide_foliage.png" width="24" alt=""> | **Hide Foliage** | Hides grass and flowers, leaves too if you want |
| <img src="docs/icons/clear_glass.png" width="24" alt=""> | **Clear Glass** | Glass you can't see but still can't walk through |
| <img src="docs/icons/fishing_line.png" width="24" alt=""> | **Custom Fishing Line** | Color and thickness of the line |
| <img src="docs/icons/custom_health.png" width="24" alt=""> | **Custom Health Color** | Hearts in your color |
| <img src="docs/icons/custom_hunger.png" width="24" alt=""> | **Custom Hunger Color** | Hunger icons in your color |
| <img src="docs/icons/custom_xp.png" width="24" alt=""> | **Custom XP Color** | XP bar and level in your color |
| <img src="docs/icons/shulker_glow.png" width="24" alt=""> | **Highlight Shulker Projectiles** | Shulker bullets glow, also through walls |
| <img src="docs/icons/elder_guardian.png" width="24" alt=""> | **Remove Elder Guardian Effect** | Hides the ghost on the screen. Mining fatigue stays |
| <img src="docs/icons/breeding_timer.png" width="24" alt=""> | **Breeding Timer** | Love time and cooldown above animals (an estimate, the server doesn't send it) |

</details>

<details>
<summary><img src="docs/icons/cat_items.png" width="20" alt=""> <b>Items</b> (17): Lock items, shulker preview, inventory search, better tooltips</summary>

| | Module | What it does |
|---|---|---|
| <img src="docs/icons/lock_items.png" width="24" alt=""> | **Lock Items** | Locked items can't be dropped or moved. Press L over a slot |
| <img src="docs/icons/anti_break.png" width="24" alt=""> | **Anti Break Tools** | Stops you from using a tool that is about to break |
| <img src="docs/icons/hotbar_guard.png" width="24" alt=""> | **Hotbar Layout** | Save your hotbar; wrong slots get a red frame |
| <img src="docs/icons/inventory_search.png" width="24" alt=""> | **Inventory Search** | Search box above your inventory and chests |
| <img src="docs/icons/shulker_preview.png" width="24" alt=""> | **Shulker Preview** | Hover a shulker box to see what is inside |
| <img src="docs/icons/quick_move.png" width="24" alt=""> | **Chest Quick Move** | Take all, put all and top up stacks with one click |
| <img src="docs/icons/enchant_preview.png" width="24" alt=""> | **Enchant Preview** | All enchantments of the three slots, not only the first one |
| <img src="docs/icons/tooltips.png" width="24" alt=""> | **Better Tooltips** | Durability in numbers, food values, max enchantment level, repair penalty |
| <img src="docs/icons/item_tracker.png" width="24" alt=""> | **Item Tracker** | Items you pick glow on the ground and get a beam |
| <img src="docs/icons/item_physics.png" width="24" alt=""> | **Item Physics** | Dropped items lie on the ground |
| <img src="docs/icons/view_model.png" width="24" alt=""> | **View Model** | Position and scale of the items in your hands |
| <img src="docs/icons/shield.png" width="24" alt=""> | **Shield** | Shield animation fixes (MC-238293), position and scale |
| <img src="docs/icons/old_animations.png" width="24" alt=""> | **1.7 Animations** | 1.7 style sword block and no item dip after a hit |
| <img src="docs/icons/totem.png" width="24" alt=""> | **Totem Tweaks** | Size of the totem pop |
| <img src="docs/icons/boat_view.png" width="24" alt=""> | **Boat Item View** | Items stay visible while you row |
| <img src="docs/icons/invisible_hand.png" width="24" alt=""> | **Invisible Hand** | See-through hand while you are invisible |
| <img src="docs/icons/fast_xp.png" width="24" alt=""> | **Fast XP** | Throws XP bottles faster while you hold use |

</details>

<details>
<summary><img src="docs/icons/cat_misc.png" width="20" alt=""> <b>Misc</b> (14): Party, waypoints, markers, chat, sounds, FPS options</summary>

| | Module | What it does |
|---|---|---|
| <img src="docs/icons/party.png" width="24" alt=""> | **Party (beta)** | Play with friends: heads on screen, shared markers, waypoints and notes. [More below](#party) |
| <img src="docs/icons/waypoints.png" width="24" alt=""> | **Waypoints** | Places with a name, color and icon, seen from far away and underground |
| <img src="docs/icons/markers.png" width="24" alt=""> | **Markers** | Middle click marks a block or mob, and your party sees it too |
| <img src="docs/icons/command_keys.png" width="24" alt=""> | **Command Keys** | A key sends a command such as `/spawn` or a chat message |
| <img src="docs/icons/chat_tweaks.png" width="24" alt=""> | **Chat Tweaks** | Time next to messages, repeated ones merged, your name highlighted |
| <img src="docs/icons/chat_history.png" width="24" alt=""> | **More Chat History** | Keeps more than 100 messages |
| <img src="docs/icons/sounds.png" width="24" alt=""> | **Sounds** | Volume of any sound by name, 0-200% |
| <img src="docs/icons/auto_reconnect.png" width="24" alt=""> | **Auto Reconnect** | Counts down and joins again after a disconnect |
| <img src="docs/icons/no_sign_gui.png" width="24" alt=""> | **No Sign GUI** | Placed signs don't open the edit screen |
| <img src="docs/icons/anti_amethyst.png" width="24" alt=""> | **Anti Amethyst Mining** | You can't break budding amethyst |
| <img src="docs/icons/anti_strip.png" width="24" alt=""> | **Anti Strip Log** | Your axe won't strip logs. Hold Shift to do it anyway |
| <img src="docs/icons/optimization.png" width="24" alt=""> | **Optimization** | FPS options, see [Performance](#performance) |
| <img src="docs/icons/entity_distance.png" width="24" alt=""> | **Entity Distance** | Separate render distance for players, mobs and items |
| <img src="docs/icons/unfocused_fps.png" width="24" alt=""> | **Unfocused FPS Limit** | Fewer FPS while the game is in the background |

</details>

Modules marked with \* are banned on many servers. They are off by default and show a warning first. See [Risky modules](#risky-modules).

**Good to know**

- **Player Health Indicators** shows players up to 32 blocks away by default. Hearts over invisible players in armor are off, because many servers ban for it.
- **WAILA** shows what a furnace or brewing stand is making only in singleplayer. Most servers don't send that.
- **Armor HUD, Item Preview and Potion Status** have three styles: plain, Vanilla GUI and Resourcepack GUI.
- **Motion Blur** is off with VulkanMod.
- **Toggle sprint and sneak** stay on after you respawn (fixes MC-263293, no setting needed).

### Party

| Party | How it works |
|---|---|
| **Who can do what** | Anyone can invite, only the leader can remove members |
| **On screen** | Heads of members with distance and name, their markers and shared waypoints |
| **Coordinates** | Only after the party votes for them |
| **Notes** | Shared notes with formatting and tasks to tick off. The author and the leader can edit or delete them |
| **Screenshots** | Sent to the party through catbox.moe, see [below](#party-screenshots-and-catboxmoe) |
| **How long it lasts** | Temporary by default. After a vote it is permanent and comes back when you meet again |
| **Different servers** | One party for all servers, or a separate one on each. On networks such as Hypixel the menu shows which server each member is on |
| **Privacy** | Goes through the party server of the mod. It never writes to the Minecraft chat |

## Modules off on some servers

Some servers ban for modules that are fine elsewhere. The mod turns those off while you play there, and your settings come back when you leave.

**Instant Hit is off on all 14 servers.** The rest:

| Server | Freelook | Health Indicators | Enemy Info | Block Auto Clicker | Chest Quick Move | No Jump Delay | Also off |
|---|:-:|:-:|:-:|:-:|:-:|:-:|---|
| **CubeClash** | off | off |   | off | off |   | Waypoints, Markers, Combat Hitboxes |
| **DonutSMP** |   | off |   | off | off | off |   |
| **Hoplite** | off | off | off | off | off | off |   |
| **Hypixel** | off | off | off | off |   | off | Reach Display, Waypoints, Markers |
| **MCC Island** | off |   | off | off |   | off |   |
| **PvP Land** |   | off | off | off | off | off | Fast XP |
| **PikaNetwork** |   |   |   | off |   | off | Clear Glass |
| **ManaCube** |   | off | off | off | off | off |   |
| **Revex.pl** | off |   | off | off | off | off | Fast XP, Highlight Shulker Projectiles, Hearts over invisible players |
| **McWariaty.pl** |   |   | off | off |   | off | Fast XP |
| **Anarchia.gg** |   |   | off | off |   | off |   |
| **PykMC.pl** |   |   |   | off |   | off |   |
| **RealCraft** |   |   |   | off |   | off | Auto Reconnect, Block Outline, Clear View |
| **Crafted.pl** |   | off | off |   | off | off |   |

- An empty field means the mod does not block it there. It does not mean the server allows it.
- The list comes from the published rules of each server, read on 2026-12-29, and from our reading of them where they are general. Rules change, so check them yourself.
- A server joined by a bare IP address is not recognized.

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

Works with Sodium, Iris, Lithium, ImmediatelyFast, Entity Culling, Xaero's Minimap, AppleSkin, BetterF3 and many more.

| Minecraft | Tested with other mods | Fabric API in the test |
|---|---|---|
| 1.21.11 | Yes | 0.141.6 |
| 26.1.2 | Yes | 0.155.3 |
| 26.2 | Yes | 0.161.0 |
| 26.3 | Yes | 0.166.2 |
| 26.4 | Only with Mod Menu, on OpenGL | 0.169.2 |

**Crash on 26.4 with Vulkan?** Switch Graphics API to OpenGL in the video settings. If the game crashes before the menu opens, set `preferredGraphicsBackend:"opengl"` in `options.txt` or add the launch argument `--graphicsBackend opengl`. Vulkan crashed in our test (`VK_ERROR_DEVICE_LOST`), so Kerf Client is not tested on it yet.

### Known problems

The first three come from the other mod, not from Kerf Client. The last two were seen only in automated tests, and no Kerf Client code appeared in the errors.

| Mod | Minecraft | What happens | What to do |
|---|---|---|---|
| Ok Zoomer 16.0.0-beta.3 | 1.21.11 | Crash on start with Java 21 | Use Java 25 |
| Perspektive 1.4.8 | 26.2 | Crash on start | Works on 26.3 |
| Iris 1.11.7 with Sodium 0.9.3 | 26.3 | Sodium blocks Iris 1.12.0 and older | Use an older Sodium |
| Xaero's World Map 1.47.2 | 26.1.2, 26.2 | Froze while leaving a world | Xaero's Minimap alone was fine |
| Sodium 0.9.2 | 26.1.2 | Crash while the test took a screenshot | Same crash without the other mods in the test |

### Using it with other mods

| Mod | What to know |
|---|---|
| Mods with the same feature | Hit color, fullbright, freelook, zoom, nametags, crosshair, toggle sprint: turn the feature on in one mod only |
| Sodium | Locks Fog Occlusion, No Error Context and Animate Only Visible Textures. Sodium has its own versions |
| Exordium | Locks HUD Caching |
| Entity Culling | Locks the Entity Culling option |
| Replay Mod | Works on 1.21.11 to 26.3. Its "RECORDING" label covers the top-left corner |
| VulkanMod 0.6.8 | Works on 1.21.11. Locks Animate Only Visible Textures, and Fog Occlusion likely has no effect |

A locked option shows the reason in the menu.

<details>
<summary><b>All tested mods and how we test</b></summary>

| Group | Mods |
|---|---|
| Performance | Sodium 0.8.14, Sodium Extra, Reese's Sodium Options, Iris 1.10.8, Lithium, FerriteCore, ImmediatelyFast 1.14.3, Entity Culling, More Culling, Cull Leaves, Exordium, Dynamic FPS, C2ME |
| HUD and interface | Zoomify, AppleSkin, BetterF3, Mouse Tweaks, Xaero's Minimap, Xaero's World Map, Jade, Inventory Profiles Next, Shulker Box Tooltip, Controlling, Continuity, Mod Menu |
| PvP and visuals | Freelook, Perspektive, Gamma Utils, Full Brightness Toggle, Hit Color, Hit Color Plus, Combat Hitbox, Nametag Tweaks, Health Indicators, Dynamic Crosshair, Crosshair Indicator, Toggle Toggle Sprint, Auto Sprint Fix, Old Combat, Not Enough Animations, Particle Rain, Subtle Effects, Debugify |

Each test started the game with Fabric Loader 0.20.1, the listed mods and every Kerf Client module turned on. No crash or mixin error came from Kerf Client. The test does not check every feature of every mod.

Some mods have no version for newer Minecraft yet, so they were not tested there: Hit Color Plus and Old Combat (26.x), Exordium and Health Indicators (26.2, 26.3), Nametag Tweaks and Crosshair Indicator (26.3).

</details>

Found a problem with a mod? Open an issue with the game log.

## Beta features

**Party** (with Party Vote) and **Animate Only Visible Textures** are marked "(beta)" in the menu. They work in our tests, but they are new and have had little use on real servers yet. If something goes wrong, please open an issue with the game log.

## Risky modules

**Instant Hit, Freelook, No Jump Delay and Block Auto Clicker** are banned on many servers. Check the rules before you join with them.

- They open a warning before they turn on.
- Once on, they stay on until you restart the game.
- They are off every time the game starts, unless you turn on "Remember risky modules" in Settings.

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
