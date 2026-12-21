<div align="center">

<img src="assets/logo_banner_ave_addon.png" alt="AVE Addon Banner" width="650">

<br><br>

<img src="assets/logo_transparan_ave_addon.png" alt="AVE Addon Logo" width="110">
&nbsp;&nbsp;&nbsp;&nbsp;
<img src="assets/logo_ave_addon.png" alt="AVE Addon Icon" width="110">

# ⚡ AVE Addon

**A utility addon for Meteor Client on Fabric, targeting Minecraft 1.21.11.**

Note: this has been Remove from my First Account to this Account.

Useful modules, camera tools, HUD customization, automation, and exploration utilities without stuffing the client with hundreds of random features.

<br>

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-brightgreen?style=for-the-badge)
![Fabric Loader](https://img.shields.io/badge/Fabric%20Loader-0.18.2-orange?style=for-the-badge)
![AVE Addon](https://img.shields.io/badge/AVE%20Addon-0.1.2-blue?style=for-the-badge)
![Meteor](https://img.shields.io/badge/Meteor%20Client-1.21.11--SNAPSHOT-red?style=for-the-badge)
![Java](https://img.shields.io/badge/Java-21-blue?style=for-the-badge)
![License](https://img.shields.io/badge/License-MIT-blue?style=for-the-badge)
![Status](https://img.shields.io/badge/Status-Active-success?style=for-the-badge)

</div>

---

## 📖 About

**AVE Addon** adds configurable client-side tools to **Meteor Client**. It targets **Minecraft 1.21.11**, **Fabric Loader 0.18.2**, and **Java 21**. The project currently builds against the Meteor Client `1.21.11-SNAPSHOT` dependency.

The project focuses on features that are actually useful while playing, testing, or developing Minecraft.

Instead of trying to become another giant client with hundreds of unrelated modules, AVE focuses on keeping things practical, lightweight, and configurable.

### Main Features

- Quality-of-life utilities
- Camera and movement tools
- HUD customization
- Automation
- Exploration tools
- Client-side utilities
- Persistent configuration

---

## 📊 Project Status

| Component | Version |
|---|---|
| Minecraft | `1.21.11` |
| Fabric Loader | `0.18.2` |
| Meteor Client | `1.21.11-SNAPSHOT` |
| AVE Addon | `0.1.2` |
| Java | `21` |
| Status | Active Development |
| License | MIT |

> **Compatibility:** These are the versions configured by the project. Meteor Client uses a snapshot dependency, so compatibility may change when that dependency is updated.

---

# Features & Modules

## Modified Scoreboard

Turns the normal server scoreboard into a customizable client-side HUD.

### Features

- 7 independent scoreboard presets
- Import the currently displayed server scoreboard
- Supports `§` color codes
- Supports `#RRGGBB` and `&#RRGGBB` colors
- Preserves formatting such as bold and italic
- Custom placeholders
- Conditional expressions
- Item counters
- Module status
- Player and world information
- Performance information
- Automatic configuration saving

Configuration:

```
.minecraft/AVE_Addon/Config/modified_scoreboard.json
```

A built-in tutorial can also generate:

```
.minecraft/AVE_Addon/modifiedscoreboard_tutorial.txt
```

---

## Screen Tweaks

A collection of display and container utilities.

### Custom Stretched Resolution

Allows you to configure a custom gameplay resolution while keeping the normal Minecraft HUD and GUI unaffected.

### Container Drop All

Adds a **Drop All** button to supported containers such as:

- Chests
- Barrels
- Other supported containers

The drop delay can be configured.

### Auto Disable

Automatically disables Screen Tweaks when:

- Disconnecting from a server
- Returning to the main menu

---

## Freecam+

A freecam implementation with additional controls and safety features.

### Features

- Move the camera independently from the player
- Keep interacting through the real player
- Separate camera and player movement
- Keep the physical player affected by normal gravity
- Automatic safety cutoffs

### Safety Options

Freecam+ can automatically disable when:

- The player takes damage
- The player changes dimension
- Another player gets too close

---

## Freelook+

Adds a smoother freelook experience without completely taking control away from normal movement.

### Features

- Independent camera rotation
- Camera collision handling
- Smooth camera transitions
- Fade-in and fade-out animations
- Continue moving while looking around
- Continue fighting while looking around

---

## Anti Trap+

Client-side entity filtering for situations where large numbers of entities create visual clutter or performance problems.

### Hide & Show

Hides selected entities from rendering while keeping them loaded normally on the client.

Disabling the module immediately restores their rendering without requiring a reconnect.

### Destroy Entities

Can discard selected client-side entities every tick.

This is intended for situations where large numbers of entities are causing client-side problems.

### Entity Filters

Supports:

- All entities except players
- Custom entity selection

Examples:

- Armor Stands
- Chest Minecarts
- Other supported entities

---

## Auto Craft

Automates common bone-related crafting tasks.

### Bone → Bone Meal

- Uses the player's 2×2 crafting grid
- Automatically converts Bones into Bone Meal
- Can automatically drop the resulting items

### Bone Meal → Bone Block

- Uses crafting tables
- Automatically converts Bone Meal into Bone Blocks
- Includes crafting interruption protection

---

## Chunk Stash

Keeps track of chunks containing storage blocks while you explore.

### Supported Storage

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
- Other supported storage blocks

Discovered locations are saved as chunk points for later reference.

---

## Spawner Finder

Finds mob spawners within your current render distance.

### Features

- Detect nearby spawners
- Highlight spawners through walls
- Useful for finding hidden spawners
- Helpful when searching for mob-farm locations

---

## NoClip Boat

Adds additional movement controls to boats.

### Features

- Boat no-clip movement
- Reduced collision pushback
- Vertical movement
- Anti-gravity handling
- Vertical velocity control

Default controls:

``
SPACE       Ascend
LEFT CTRL   Descend
``

---

## No Sign GUI

Stops the sign-editing screen from opening automatically when placing signs.

Optional debug mode can display:

- Sign contents
- Sign NBT data

Useful when testing sign-related mechanics.

---

## Hand Speed

Controls how the player's hand swing animation behaves.

### Features

- Custom swing duration
- Native swing timing override
- Customizable hand-swing behavior

---

## Additional Modules in the Current Build

The current build also includes:

- **Block ESP** — Highlights configured blocks with boxes and tracers, with an optional persistent position cache.
- **Block Entity Debug** — Scans, filters, and highlights block entities with tracers and notifications.
- **Auto Order** and **Drop Item Spawner** — Automate selected container transfers and clicks with configurable delays.
- **Totem Warn** — Displays a HUD warning when a Totem of Undying is missing from the configured hand or hands.
- **Region Map** — Shows a configurable regional grid map HUD.
- **Packet Send Limit** — Limits selected client-to-server packet traffic.
- **Glint** — Adds configurable enchantment glint visuals to selected items.
- **Drill Helper** — Keeps the drill's 3×3×1 mining shape consistent across directions.
- **Find Trident** — Highlights Tridents held by entities or dropped nearby.
- **Animate Trident** — Customizes the Riptide dash animation and other-hand pose.
- **Hand Animation** — Offers a smooth swing mode and an Anubis-style lowered viewmodel.
- **Get Command Block** — Creative-only utility; its placement behavior requires logical-server support.

---

## Player Online List

Keeps track of players currently online on the server.

### Features

- Online player tracking
- Player filtering
- Chat notifications
- HUD notifications

---

## Disable AO

Disables Minecraft's Ambient Occlusion rendering.

This removes additional block shadowing created by Ambient Occlusion and may reduce rendering workload in some situations.

---

## Coordinates

A simple HUD for displaying player location.

Displays:

``
X
Y
Z
Facing Direction
Dimension
``

---

## Disconnect Button

Adds a quick way to disconnect from the current server.

### Features

- Configurable disconnect keybind
- Optional button overlay
- Quick server disconnect

---

## Get Trident

Automates finding and interacting with Trial Chamber Vaults when searching for Tridents.

### Vault Scanner

- Finds nearby Trial Vaults
- Targets the nearest relevant Vault
- Can lock the camera onto the target
- Works while holding a Trial Key

### Reward Detection

The module checks the rotating reward preview inside the Vault.

When a Trident is detected, it can automatically interact with the Vault using the configured timing.

### Settings

- Interaction delay
- Optional chat notifications

---

## Reconnect

Provides a custom disconnect and reconnect workflow.

### Singleplayer Protection

Reconnect automatically disables itself in singleplayer.

``
Sorry!, this module does not work in singleplayer!
``

### Disconnect

Configure how long AVE should wait before disconnecting.

The process can be cancelled before the timer finishes.

### Reconnect

After disconnecting, AVE can automatically reconnect to the previous server after a configurable delay.

### Custom Reconnect Screen

Displays a custom reconnect screen during the countdown.

Supports:

- Title
- Subtitle
- Actionbar

### Placeholders

``
{timer}
{server-ip}
{port}
``

Supports `&` color codes.

---

## Animate Outline

Adds smooth animation to Minecraft's block-selection outline.

### Customization

Configure:

- Fill color
- Fill opacity
- Outline color
- Outline opacity
- Animation speed

### Shape Modes

```
Both
Lines
Sides
```

### Extra Features

- Smooth transitions between blocks
- Fade-out when looking at air
- Hides the outline when inside a solid block
- Can disable itself while Meteor Freecam is active

---

## Config Manager

AVE Addon includes a centralized configuration system for module settings and persistent data.

### Configuration Directory

``
.minecraft/AVE_Addon/Config/
``

### Stored Data

The configuration system handles:

- Module settings
- Scoreboard presets
- Persistent module data

AVE also uses I/O debouncing where appropriate to avoid unnecessary disk writes.

---

# Modified Scoreboard Placeholders

Modified Scoreboard includes a dynamic placeholder system for creating custom HUDs.

## Dynamic Placeholders

| Placeholder | Description | Example |
|---|---|---|
| `%item_count:<item_id>%` | Counts an item in the player's inventory | `%item_count:totem_of_undying%` |
| `%module:<module_name>%` | Checks whether a Meteor module is enabled | `%module:FreecamPlus%` |

### Examples

``
%item_count:totem_of_undying%
%item_count:end_crystal%
%item_count:obsidian%

%module:FreecamPlus%
%module:AntiTrap%
%module:KillAura%
``

---

## Player & Inventory

| Placeholder | Description |
|---|---|
| `%player%` | Current username |
| `%health%` | Current health |
| `%max_health%` | Maximum health |
| `%food%` | Hunger level |
| `%armor%` | Armor points |
| `%totems%` | Totem count |
| `%free_slots%` | Empty inventory slots |
| `%selected_item%` | Main-hand item |
| `%selected_item_count%` | Main-hand stack count |
| `%offhand%` | Offhand item |

---

## World & Performance

| Placeholder | Description |
|---|---|
| `%x%` | X coordinate |
| `%y%` | Y coordinate |
| `%z%` | Z coordinate |
| `%facing%` | Current facing direction |
| `%dimension%` | Current dimension |
| `%biome%` | Current biome |
| `%speed%` | Movement speed in blocks/second |
| `%fps%` | Current FPS |
| `%ping%` | Server latency |
| `%server_ip%` | Current server address |
| `%online_players%` | Online player count |
| `%enabled_modules%` | Number of active Meteor modules |
| `%session_time%` | Current server session duration |

---

## Number Formatting

Syntax:

``
%key:format%
``

Examples:

``
%health:0%
%health:0.0%
%speed:0.00%
%x:0%
``

Example results:

``
%health:0%      → 18
%health:0.0%    → 18.5
%speed:0.00%    → 7.25
%x:0%           → 15
``

---

## Conditional Expressions

Syntax:

``
%if:expression?true_value:false_value%
``

Supported operators:

``
==
!=
<
>
<=
>=
``

### Low Health Warning

```
%if:%health%<10?§c§lWARNING DANGER!:§aSAFE%
```

### Module Status

```
Freecam: %if:%module:FreecamPlus%==ON?§aActive:§cOff%
```

### Totem Warning

```
Totems: %if:%item_count:totem_of_undying%<3?§c§lCRITICAL:§aSAFE%
```

---

# Screenshots

<div align="center">

| Modified Scoreboard | Freecam+ |
|:---:|:---:|
| <img src="assets/screenshots/scoreboard.png" alt="Modified Scoreboard Preview" width="400"> | <img src="assets/screenshots/freecam.png" alt="Freecam+ Preview" width="400"> |

| Chunk Stash | Spawner Finder |
|:---:|:---:|
| <img src="assets/screenshots/chunkstash.png" alt="Chunk Stash Preview" width="400"> | <img src="assets/screenshots/spawnerfinder.png" alt="Spawner Finder Preview" width="400"> |

</div>

---

# Default Keybinds

| Action | Default Key |
|---|---|
| Open Meteor Client | `Right Shift` |
| Freecam Sprint | `Left CTRL` / `Right CTRL` |
| Ascend Boat / Freecam | `SPACE` |
| Descend Boat / Freecam | `LEFT SHIFT` / `LEFT CTRL` |

> Keybinds can be changed through Meteor Client's settings where supported.

---

# Installation

## Requirements

- Minecraft Java Edition `1.21.11`
- Fabric Loader `0.18.2`
- Meteor Client compatible with the configured `1.21.11-SNAPSHOT` dependency
- Java `21`

## Installation

### 1. Download AVE Addon

Download the latest release from:

**[AVE Addon Releases](https://github.com/Arvie1290/AVE-Addon/releases)**

### 2. Install Dependencies

Install:

- Fabric Loader
- Fabric API
- Meteor Client
- Java 21

Make sure everything is configured for Minecraft `1.21.11`.

### 3. Install the Mods

Place the required JAR files into:

```
.minecraft/mods/
```

At minimum:

```
Meteor Client.jar
AVE-Addon.jar
```

### 4. Launch Minecraft

Launch Minecraft using your Fabric `1.21.11` profile.

If everything is installed correctly, AVE Addon will load alongside Meteor Client.

---

# Building From Source

Want to build AVE yourself?

### Clone the Repository

```
git clone https://github.com/Arvie1290/AVE-Addon.git
cd AVE-Addon
```

### Build

Linux/macOS:

```
./gradlew build
```

Windows:

```
gradlew.bat build
```

The compiled JAR will be available in:

```
build/libs/
```

(or you can use Build_Linux.sh)

---

# Configuration

AVE Addon stores its configuration under:

```
.minecraft/AVE_Addon/Config/
```

Configuration is stored using structured JSON serialization.

The system handles:

- Module settings
- Scoreboard presets
- Persistent module data

I/O debouncing is used where appropriate to reduce unnecessary disk writes.

---

# License

AVE Addon is released under the **MIT License**.

See [`LICENSE`](LICENSE) for the complete license text.

---

<div align="center">

## ⚡ AVE Addon

**Useful features. Clean configuration. Less unnecessary bloat.**

Made for **Meteor Client + Fabric 1.21.11**.

</div>
