<div align="center">

<img src="assets/logo_banner_ave_addon.png" alt="AVE Addon Banner" width="650">

# ⚡ AVE Addon

**A utility addon for Meteor Client on Fabric, built for Minecraft 1.21.11.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-brightgreen?style=for-the-badge)
![Fabric Loader](https://img.shields.io/badge/Fabric%20Loader-0.18.2-orange?style=for-the-badge)
![Version](https://img.shields.io/badge/AVE%20Addon-0.1.2-blue?style=for-the-badge)
![Java](https://img.shields.io/badge/Java-21-blue?style=for-the-badge)
![License](https://img.shields.io/badge/License-MIT-blue?style=for-the-badge)

</div>

> This project moved here from my first account.

## What is this?

AVE adds a handful of tools to Meteor Client: camera stuff, HUD customization, automation and exploration helpers. I wanted things I'd actually use, not a giant client stuffed with hundreds of random features.

It's still in active development. It builds against Meteor Client `1.21.11-SNAPSHOT`, so a snapshot update can break things.

Many servers don't allow this kind of mod. Check the rules before you use it, or you might get banned.

## Install

You need Minecraft Java `1.21.11`, Java `21`, Fabric Loader `0.18.2`, Fabric API and a matching Meteor Client.

1. Grab the AVE `.jar` from [Releases](https://github.com/67Gamercaz/AVE-Addon/releases) (not the "Source code" zip).
2. Put it in `.minecraft/mods/` together with Meteor Client and Fabric API.
3. Launch your Fabric `1.21.11` profile.

Press `Right Shift` to open Meteor.

## Modules

### Camera and display

- **Freecam+**: move the camera on its own while still interacting through your real player. Can switch itself off when you take damage, change dimension, or someone gets too close.
- **Freelook+**: look around while you keep moving and fighting, with camera collision and smooth fades.
- **Screen Tweaks**: custom stretched resolution without messing up the HUD and GUI, plus a configurable **Drop All** button for containers. It can turn off when you disconnect.
- **Animate Outline**: a smooth, customizable block outline (color, opacity, speed, lines and/or sides).
- **Disable AO**: turns off Ambient Occlusion.
- **Glint**: enchantment glint on items you pick.
- **Hand Speed**, **Hand Animation**, **Animate Trident**: tweak swing timing, viewmodel and the Riptide animation.

### HUD

- **Modified Scoreboard**: turn the server scoreboard into your own HUD ([details below](#modified-scoreboard)).
- **Coordinates**: X, Y, Z, facing and dimension.
- **Region Map**: a configurable region grid.
- **Player Online List**: tracks who's online, with filters and notifications.
- **Totem Warn**: warns you when your hand is missing a Totem.

### Finding things

- **Chunk Stash**: remembers chunks with storage blocks (chests, barrels, shulkers, hoppers, furnaces and more).
- **Spawner Finder**: highlights spawners in render distance, even through walls.
- **Block ESP**: boxes and tracers for blocks you choose, with an optional position cache.
- **Block Entity Debug**: scan, filter and highlight block entities.
- **Find Trident**: highlights held or dropped Tridents.

### Automation

- **Auto Craft**: Bones to Bone Meal (2×2 grid, optional drop), and Bone Meal to Bone Blocks (crafting table).
- **Get Trident**: watches Trial Vault previews while you hold a Trial Key and interacts when a Trident shows up.
- **Auto Order** and **Drop Item Spawner**: automated container clicks and transfers with adjustable delays.
- **Drill Helper**: keeps the 3×3×1 mining shape consistent in every direction.

### Utility and movement

- **Reconnect**: disconnects after a timer and rejoins for you, with a custom screen. Text supports `{timer}`, `{server-ip}`, `{port}` and `&` color codes. Multiplayer only.
- **Disconnect Button**: a keybind or on-screen button to leave fast.
- **Anti Trap+**: hides or discards client-side entities when there are so many they lag or clutter your screen.
- **NoClip Boat**: boat no-clip with vertical control.
- **No Sign GUI**: stops the sign editor from popping up. Debug mode can show sign text and NBT.
- **Packet Send Limit**: limits selected packets you send.
- **Get Command Block**: creative only, and placing it needs logical-server support.

## Controls

| Action | Default key |
|---|---|
| Open Meteor | `Right Shift` |
| Freecam sprint | `Ctrl` |
| Boat / Freecam up | `Space` |
| Boat / Freecam down | `Left Shift` / `Left Ctrl` |

You can rebind these in Meteor's settings where supported.

## Modified Scoreboard

You get 7 presets, can import the server's current scoreboard, and use `§`, `#RRGGBB` or `&#RRGGBB` colors. Changes save automatically to:

```
.minecraft/AVE_Addon/Config/modified_scoreboard.json
```

The built-in tutorial can generate `.minecraft/AVE_Addon/modifiedscoreboard_tutorial.txt`.

### Placeholders

| Group | Placeholders |
|---|---|
| Player | `%player%` `%health%` `%max_health%` `%food%` `%armor%` |
| Inventory | `%totems%` `%free_slots%` `%selected_item%` `%selected_item_count%` `%offhand%` `%item_count:<item_id>%` |
| World | `%x%` `%y%` `%z%` `%facing%` `%dimension%` `%biome%` `%speed%` (blocks/s) |
| Session | `%fps%` `%ping%` `%server_ip%` `%online_players%` `%enabled_modules%` `%session_time%` |
| Modules | `%module:<module_name>%` |

**Number format:** `%health:0%` gives `18`, `%health:0.0%` gives `18.5`.

**Conditions:** `%if:expression?true:false%` with `==` `!=` `<` `>` `<=` `>=`.

```
%if:%health%<10?§c§lDANGER:§aSAFE%
Freecam: %if:%module:FreecamPlus%==ON?§aActive:§cOff%
Totems: %if:%item_count:totem_of_undying%<3?§c§lLOW:§aOK%
```

## Screenshots

| Modified Scoreboard | Freecam+ |
|:---:|:---:|
| <img src="assets/screenshots/scoreboard.png" alt="Modified Scoreboard" width="400"> | <img src="assets/screenshots/freecam.png" alt="Freecam+" width="400"> |
| **Chunk Stash** | **Spawner Finder** |
| <img src="assets/screenshots/chunkstash.png" alt="Chunk Stash" width="400"> | <img src="assets/screenshots/spawnerfinder.png" alt="Spawner Finder" width="400"> |

## Build it yourself

```bash
git clone https://github.com/67Gamercaz/AVE-Addon.git
cd AVE-Addon
./gradlew build        # Windows: gradlew.bat build
```

The jar ends up in `build/libs/`. On Linux you can also use `Build_Linux.bash`.

## Config

Module settings, scoreboard presets and other saved data are stored as JSON in `.minecraft/AVE_Addon/Config/`.

## License

[MIT](LICENSE)
