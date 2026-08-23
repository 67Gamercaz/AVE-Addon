<div align="center">

<img src="assets/logo_banner_ave_addon.png" alt="AVE Addon Banner" width="650">

<br><br>

<img src="assets/logo_transparan_ave_addon.png" alt="AVE Addon Logo" width="110">
&nbsp;&nbsp;&nbsp;&nbsp;
<img src="assets/logo_ave_addon.png" alt="AVE Addon Icon" width="110">

# ⚡ AVE Addon

**A lightweight utility addon for Meteor Client on Fabric 1.21.11**

*Polished utility features, camera tools, HUD customization, automation, and exploration tools without turning the addon into a bloated mess.*

<br>

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-brightgreen?style=for-the-badge)
![Fabric](https://img.shields.io/badge/Fabric-Supported-orange?style=for-the-badge)
![Meteor](https://img.shields.io/badge/Meteor%20Client-1.21.11-red?style=for-the-badge)
![Java](https://img.shields.io/badge/Java-21-blue?style=for-the-badge)
![License](https://img.shields.io/badge/License-MIT-blue?style=for-the-badge)
![Status](https://img.shields.io/badge/Status-Active-success?style=for-the-badge)

</div>

---

## 📑 Table of Contents

- [📖 About](#-about)
- [📊 Project Status](#-project-status)
- [✨ Features & Modules](#-features--modules)
    - [Modified Scoreboard](#-modified-scoreboard)
    - [Screen Tweaks](#-screen-tweaks)
    - [Freecam+](#-freecam)
    - [Freelook+](#-freelook)
    - [Anti Trap+](#-anti-trap)
    - [Auto Craft Bone Meal & Bone Block](#-auto-craft-bone-meal--bone-block)
    - [Chunk Stash](#-chunk-stash)
    - [Spawner Finder](#-spawner-finder)
    - [NoClip Boat](#-noclip-boat)
    - [No Sign GUI](#-no-sign-gui)
    - [Hand View Plus](#-hand-view-plus)
    - [Player Online List](#-player-online-list)
    - [Disable AO](#-disable-ao)
    - [Coordinates](#-coordinates)
    - [Disconnect Button](#-disconnect-button)
    - [Get Trident](#-get-trident)
    - [Reconnect](#-reconnect)
    - [Animate Outline](#-animate-outline)
    - [Config Manager](#-config-manager)
- [📸 Screenshots](#-screenshots)
- [📌 Placeholder Reference](#-placeholder-reference)
- [⌨️ Default Keybinds](#️-default-keybinds)
- [📦 Installation](#-installation)
- [🛠️ Building from Source](#️-building-from-source)
- [📜 License](#-license)

---

## 📖 About

**AVE Addon** is a lightweight utility addon developed exclusively for **Fabric 1.21.11** and designed to integrate with **Meteor Client 1.21.11**.

Instead of attempting to provide hundreds of unrelated modules, AVE Addon focuses on:

- Quality-of-life utilities
- Advanced camera controls
- Custom HUD and scoreboard functionality
- Automation utilities
- Exploration tools
- Persistent configuration
- Lightweight and configurable features

The goal is to keep the addon practical, organized, and easy to configure.

---

## 📊 Project Status

| Component | Target |
|---|---|
| **Minecraft** | `1.21.11` |
| **Fabric** | `1.21.11` |
| **Meteor Client** | `1.21.11` |
| **Java** | `21` |
| **Status** | Active Development |
| **License** | MIT |

> **Compatibility Note:** AVE Addon currently targets Minecraft 1.21.11 and Meteor Client 1.21.11.

---

# ✨ Features & Modules

## 📊 Modified Scoreboard

### Universal Client HUD Engine

Modified Scoreboard can override the server scoreboard in real time or transform it into a dynamic client-side dashboard.

### Features

- **7 Preset Slots**
    - Seven independent scoreboard configuration slots.
    - Switch between presets without rebuilding the configuration.

- **Fetch Existing Scoreboard**
    - Copies the active server scoreboard.
    - Supports legacy Minecraft color codes such as `§`.
    - Supports Paper-style hex colors such as `#RRGGBB` and `&#RRGGBB`.
    - Preserves formatting such as bold and italic.
    - Preserves the original line order.

- **Persistent Configuration**
    - Automatically saves configurations to:
      `.minecraft/AVE_Addon/Config/modified_scoreboard.json`
    - Includes I/O debouncing to reduce unnecessary disk writes.

- **Placeholder Engine**
    - Item counters
    - Module status
    - Number formatting
    - Conditional expressions
    - Player information
    - World information
    - Performance information

### Built-in Tutorial

A **Tutorial / Guide** button is available inside the module GUI.

It can generate and open:

```text
.minecraft/AVE_Addon/modifiedscoreboard_tutorial.txt
```

---

## 🖥️ Screen Tweaks

Provides display and container-management utilities.

### Custom Stretched Resolution

- Custom gameplay screen width and height.
- Uses center-pivot camera alignment.
- Changes the 3D camera projection.
- Does not intentionally stretch:
    - Player UI
    - HUD
    - Hotbar
    - ClickGUI

### Container Drop All

Adds a custom **Drop All** button to supported container GUIs such as:

- Chests
- Barrels
- Other supported containers

The feature can automatically empty inventory slots with a configurable tick delay.

### Auto Disable on Leave

Automatically disables the module when:

- Disconnecting from a server
- Returning to the main menu

---

## 🎥 Freecam+

An enhanced freecam implementation with additional gameplay-oriented controls.

### Features

- Detached camera movement.
- Continue interacting through the real player.
- Camera and player input are isolated.
- Physical player continues following vanilla gravity.
- Automatic safety cutoffs.

### Safety Cutoffs

Freecam+ can automatically disable when:

- The player takes damage.
- The dimension changes.
- A nearby player is detected.

---

## 👀 Freelook+

A smoother alternative to vanilla freelook behavior.

### Features

- Independent camera rotation.
- Camera no-collision support.
- Smooth fade-in animation.
- Smooth fade-out animation.
- Continue moving normally while looking around.
- Continue fighting while looking around.

---

## 🛡️ Anti Trap+

Client-side entity filtering intended to reduce visual clutter and deal with entity-heavy situations.

### Mode 1: Hide and Show

- Disables rendering of selected entities locally.
- Entities remain loaded in client memory.
- Entities immediately become visible again when the module is disabled.
- Does not require reconnecting to the server.

### Mode 2: Destroy Entities

- Performs client-side entity memory discards on selected targets each tick.
- Intended for situations involving large numbers of entities or entity-based lag.

### Entity Filtering

Supports:

- All entities except players
- Custom entity selection

Examples include:

- Armor Stands
- Chest Minecarts
- Other selectable entities

Rendering can be refreshed immediately after changing filtering settings.

---

## 🦴 Auto Craft Bone Meal & Bone Block

Automation utilities for converting bone-related materials.

### Auto Craft Bone Meal

- Converts Bones into Bone Meal.
- Uses the player's 2×2 crafting grid.
- Supports automatic dropping.
- Intended for farming-related workflows.

### Auto Craft Bone Block

- Converts Bone Meal into Bone Blocks.
- Uses crafting tables.
- Includes crafting interruption safety handling.

---

## 📦 Chunk Stash

Automatically records chunks containing supported storage blocks while exploring.

### Supported Storage

Includes:

- Chest
- Trapped Chest
- Barrel
- Shulker Box
- Hopper
- Furnace
- Blast Furnace
- Smoker
- Dropper
- Dispenser
- And other supported storage blocks

Discovered storage locations are automatically saved as chunk points for later reference.

---

## 🧱 Spawner Finder

Searches for mob spawners within render distance.

### Features

- Detects mob spawners.
- Highlights discovered spawners through walls.
- Helps locate hidden spawners during cave exploration.
- Useful for locating potential mob-farm locations.

---

## 🛶 NoClip Boat

Provides additional boat movement controls for passing through solid obstacles.

### Features

- Boat no-clip movement.
- Reduces collision pushback.
- Vertical movement controls:
    - `SPACE` to ascend
    - `CTRL` to descend
- Anti-gravity handling.
- Vertical velocity locking to prevent unwanted falling.

---

## 🚫 No Sign GUI

Prevents sign-editing GUIs from opening automatically when placing signs.

### Optional Debugging

Can optionally log:

- Sign contents
- Sign NBT data

Useful for debugging sign-related behavior.

---

## 🖐️ Hand View Plus

Provides customization for player hand swing behavior.

### Features

- Custom hand swing duration.
- Native swing timing override.
- Can be used for custom hand-swing speeds and visual effects.

---

## 👥 Player Online List

Tracks players currently online on the connected server.

### Features

- Online player tracking.
- Player filtering.
- Customizable chat notifications.
- Customizable HUD notifications.

---

## 💡 Disable AO

Disables Ambient Occlusion rendering.

### Purpose

- Removes block shadowing caused by Ambient Occlusion.
- Produces a brighter visual appearance.
- Can reduce rendering workload in some situations.

---

## 📍 Coordinates

A lightweight HUD displaying player position information.

### Displays

- `X`
- `Y`
- `Z`
- Facing direction
- Current dimension

---

## 🔌 Disconnect Button

Provides a quick way to leave a server.

### Features

- Configurable disconnect hotkey.
- Optional button overlay.
- Useful for quickly leaving during situations where immediate disconnection is needed.

---

## 🔱 Get Trident

Automates the process of retrieving Tridents from Trial Chamber Vaults.

### Vault Scanner

- Finds nearby Trial Vaults.
- Uses the player's camera to target the nearest relevant Vault.
- Can lock the camera onto the target while holding a Trial Key.

### Item Inspection

Scans the rotating reward preview inside the Vault.

### Auto-Unlock

When a Trident appears in the reward preview:

- Detects the displayed item.
- Automatically interacts with the Vault.
- Uses the Trial Key at the configured timing.

### Settings

- Configurable interaction delay in ticks.
- Optional chat status notifications.

---

## 🔄 Reconnect

Provides a custom disconnect and reconnect workflow.

### Singleplayer Protection

If enabled inside a singleplayer world, the module automatically disables itself and displays:

```text
Sorry!, this module does not work in singleplayer!
```

### Disconnect Delay

- Configurable delay before disconnecting.
- Cancelling the module before the delay expires cancels the disconnect process.

### Reconnect Delay

- Configurable countdown before reconnecting.
- Automatically attempts to reconnect to the previous server.

### Custom Reconnect Screen

Intercepts the vanilla disconnect screen and displays a custom reconnect interface during the countdown.

### Dynamic Text

Supports customizable:

- Title
- Subtitle
- Actionbar

Supported placeholders:

```text
{timer}
{server-ip}
{port}
```

Supports `&` color codes.

---

## 🔲 Animate Outline

Smoothly animates the block-selection outline when moving the crosshair between blocks.

### Customization

Supports separate configuration for:

- Fill color
- Fill opacity
- Outline color
- Outline opacity

### Shape Modes

- `Both`
- `Lines`
- `Sides`

### Animation

- Configurable animation speed.
- Smooth block-to-block transitions.
- Fade-out animation when looking at air.

### Inside-Block Protection

Automatically hides the selection outline when the camera is inside a solid block.

### Freecam Support

Can automatically disable outline rendering while Meteor Client's Freecam is active.

---

## ⚙️ Config Manager

AVE Addon includes a centralized configuration system for module settings and persistent data.

### Centralized Directory

Configuration files are stored under:

```text
.minecraft/AVE_Addon/Config/
```

### Type-Safe JSON Persistence

Uses structured GSON serialization for:

- Module settings
- Presets
- Saved data

### I/O Protection

Includes I/O debouncing to reduce unnecessary disk writes when settings are changed rapidly.

---

# 📸 Screenshots

<div align="center">

| Modified Scoreboard HUD | Freecam+ View |
|:---:|:---:|
| <img src="assets/screenshots/scoreboard.png" alt="Modified Scoreboard Preview" width="400"> | <img src="assets/screenshots/freecam.png" alt="Freecam+ Preview" width="400"> |

| Chunk Stash Finder | Spawner Finder |
|:---:|:---:|
| <img src="assets/screenshots/chunkstash.png" alt="Chunk Stash Preview" width="400"> | <img src="assets/screenshots/spawnerfinder.png" alt="Spawner Finder Preview" width="400"> |

</div>

---

# 📌 Placeholder Reference

The Modified Scoreboard module includes a dynamic placeholder system.

## 1. ⚙️ Dynamic Parameterized Placeholders

| Placeholder | Description | Example | Output |
|---|---|---|---|
| `%item_count:<item_id>%` | Counts an item in the player's inventory using its Minecraft Registry ID. | `%item_count:totem_of_undying%` | `12` |
| `%module:<module_name>%` | Checks whether a Meteor Client module is active. | `%module:FreecamPlus%` | `ON` / `OFF` |

### Examples

```text
%item_count:totem_of_undying%
%item_count:end_crystal%
%item_count:obsidian%

%module:FreecamPlus%
%module:AntiTrap%
%module:KillAura%
```

---

## 2. 👤 Player & Inventory

| Placeholder | Description | Example |
|---|---|---|
| `%player%` | Current player username. | `gamer__caz` |
| `%health%` | Current player health. | `20.0` |
| `%max_health%` | Maximum player health. | `20.0` |
| `%food%` | Current hunger level. | `18` |
| `%armor%` | Equipped armor points. | `20` |
| `%totems%` | Totem of Undying count. | `8` |
| `%free_slots%` | Empty inventory slots. | `14` |
| `%selected_item%` | Main-hand item name. | `Netherite Sword` |
| `%selected_item_count%` | Main-hand item stack count. | `1` |
| `%offhand%` | Current offhand item. | `Totem of Undying` |

---

## 3. 📍 World, Movement & Performance

| Placeholder | Description | Example |
|---|---|---|
| `%x%` | Player X coordinate. | `15.018` |
| `%y%` | Player Y coordinate. | `189.0` |
| `%z%` | Player Z coordinate. | `-7.927` |
| `%facing%` | Direction the player is facing. | `SOUTH` |
| `%dimension%` | Current dimension. | `Overworld` |
| `%biome%` | Current biome. | `plains` |
| `%speed%` | Movement speed in Blocks Per Second. | `5.4` |
| `%fps%` | Current client FPS. | `60` |
| `%ping%` | Current server latency. | `45ms` |
| `%server_ip%` | Current server address. | `relxmc.com` |
| `%online_players%` | Current online player count. | `35` |
| `%enabled_modules%` | Number of active Meteor modules. | `12` |
| `%session_time%` | Time since joining the server. | `1h 25m` |

---

## 4. 🎨 Formatters & Conditional Expressions

### Decimal Formatter

Syntax:

```text
%key:format%
```

Examples:

```text
%health:0%
%health:0.0%
%speed:0.00%
%x:0%
```

Example output:

```text
%health:0%      → 18
%health:0.0%    → 18.5
%speed:0.00%    → 7.25
%x:0%           → 15
```

---

### Conditional Logic

Syntax:

```text
%if:expression?true_value:false_value%
```

Supported operators:

```text
==
!=
<
>
<=
>=
```

### Example: Low Health Warning

```text
%if:%health%<10?§c§lWARNING DANGER!:§aSAFE%
```

### Example: Module Status

```text
Freecam: %if:%module:FreecamPlus%==ON?§aActive:§cOff%
```

### Example: Totem Warning

```text
Totems: %if:%item_count:totem_of_undying%<3?§c§lCRITICAL:§aSAFE%
```

---

# ⌨️ Default Keybinds

| Action | Default Keybind |
|---|---|
| **Open Meteor Client** | `Right Shift` |
| **Sprint Freecam** | `Left CTRL` / `Right CTRL` |
| **Ascend Boat / Freecam** | `SPACE` |
| **Descend Boat / Freecam** | `LEFT SHIFT` / `LEFT CTRL` |

> Keybinds can be changed through the Meteor Client settings where supported.

---

# 📦 Installation

## Requirements

Before installing AVE Addon, make sure you have:

- **Minecraft Java Edition `1.21.11`**
- **Fabric Loader `1.21.11`**
- **Fabric API `1.21.11`**
- **Meteor Client `1.21.11`**
- **Java `21`**

## Installation Steps

### 1. Download AVE Addon

Download the latest release from:

**[AVE Addon Releases](https://github.com/Arvie1290/AVE-Addon/releases)**

### 2. Install the Dependencies

Make sure Fabric Loader, Fabric API, Meteor Client, and Java 21 are installed and configured for Minecraft 1.21.11.

### 3. Add the Mods

Place the following JAR files into:

```text
.minecraft/mods/
```

```text
Meteor Client.jar
AVE-Addon.jar
```

### 4. Launch Minecraft

Launch Minecraft using your Fabric 1.21.11 profile.

If everything is installed correctly, AVE Addon should load alongside Meteor Client.

---

# 🛠️ Building from Source

If you want to compile AVE Addon yourself, you can build it directly from the repository.

## 1. Clone the Repository

```bash
git clone https://github.com/Arvie1290/AVE-Addon.git
cd AVE-Addon
```

## 2. Build the Project

Run the Gradle wrapper:

```bash
./gradlew build
```

On Windows:

```powershell
gradlew.bat build
```

## 3. Find the Built JAR

After a successful build, the compiled artifact will be available in:

```text
build/libs/
```

Use the generated AVE Addon JAR from that directory.

---

# 📜 License

AVE Addon is released under the **MIT License**.

See the repository's `LICENSE` file for the complete license text.

---

<div align="center">

**⚡ AVE Addon**

*Lightweight utilities. Practical features. Less unnecessary bloat.*

</div>
