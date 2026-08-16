<div align="center">

<img src="assets/logo_banner_ave_addon.png" alt="AVE Banner" width="650">

<br><br>

<img src="assets/logo_transparan_ave_addon.png" alt="Transparent Logo" width="110">
&nbsp;&nbsp;&nbsp;&nbsp;
<img src="assets/logo_ave_addon.png" alt="Icon" width="110">

# ⚡ AVE Addon

**A lightweight utility addon for Meteor Client on Fabric 1.21.11**  
*Built with ❤️ (and questionable sanity) for the Minecraft community.*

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
- [📌 Placeholder Reference Guide](#-placeholder-reference-guide-modified-scoreboard)
- [⌨️ Keybinds](#️-default-keybinds)
- [📦 Installation (For Regular Users)](#-installation-for-regular-users)
- [🛠️ Building from Source](#️-building--compiling-from-source)
- [📜 License](#-license)

---

## 📖 About

**AVE Addon** is a lightweight utility mod developed exclusively for **Fabric 1.21.11** and designed to integrate seamlessly with **Meteor Client 1.21.11**.

Instead of becoming another bloated client filled with hundreds of useless modules, AVE Addon focuses on providing polished quality-of-life features, advanced camera utilities, custom HUD engines, automation, and exploration tools while remaining lightweight, fast, and easy to configure.

---

## 📊 Project Status

- **Status:** Active Development
- **Target Minecraft Version:** `1.21.11`
- **Target Meteor Client Version:** `1.21.11`
- **Java Requirements:** `Java 21`

---

## ✨ Features & Modules

### 📊 Modified Scoreboard (Universal Client HUD Engine)
Override the server scoreboard in real-time or transform it into a fully dynamic Client Dashboard:
* **7 Presets Memory:** Switch between 7 independent configuration slots on the fly.
* **Fetch Existing Scoreboard:** Copy active server scoreboards including legacy color codes (`§`), Paper Hex gradients (`#RRGGBB` / `&#RRGGBB`), formatting (bold, italic), and exact line order with a single click.
* **Auto-Save & I/O Protection:** Configs automatically persist in `.minecraft/AVE_Addon/Config/modified_scoreboard.json` with built-in I/O debouncing.
* **Universal Placeholder Engine:** Supports parameterized item counters (`%item_count:item_id%`), module status triggers (`%module:ModuleName%`), number formatters (`%key:0.0%`), and conditional expressions (`%if:...%`).

> 💡 **In-Game Tutorial Included:** Click the `[ Tutorial / Guide ]` button inside the module's GUI to automatically create and open a full guide file on your desktop (`.minecraft/AVE_Addon/modifiedscoreboard_tutorial.txt`).

### 🖥️ Screen Tweaks
Display resolution and container management utilities:
* **Custom Stretched Resolution:** Customize gameplay screen width and height dynamically with true **Center Pivot Alignment**. Alters 3D camera projection without distorting or stretching player UI, HUD, Hotbar, or ClickGUI.
* **Container Drop All:** Injects a custom `Drop All` button directly into container GUIs (chests, barrels, etc.) to automatically empty inventory slots with configurable tick delays.
* **Auto Disable on Leave:** Automatically toggles off the module when disconnecting from a server or quitting to the main menu.

### 🎥 Freecam+
An enhanced implementation inspired by Meteor Client's Freecam with additional gameplay improvements:
* **Detached Cinematic Camera:** Mine and interact using your real player while controlling the detached camera.
* **Input Isolation:** Complete keyboard input isolation while physical player continues obeying vanilla gravity.
* **Safety Cutoffs:** Automatically disables upon damage received, dimension changes, or nearby player detection.

### 👀 Freelook+
A smoother alternative to the vanilla freelook experience:
* Independent camera rotation with **Camera No Collision**.
* Smooth **Fade-In / Fade-Out** animations.
* Continue moving and fighting normally while looking around.

### 🛡️ Anti Trap+
Client-side entity filtering to reduce visual clutter or escape obstructive traps:
* **Mode 1 (Hide and Show):** Disables entity rendering locally while keeping entities safely loaded in client memory. Hidden entities immediately reappear when deactivated without needing to relog.
* **Mode 2 (Destroy Entities):** Performs client-side memory discards on target entities each tick to clean up heavy lag or entity traps.
* **Filtering:** Target all entities except players, or use the custom entity picker (`Armor Stand`, `Chest Minecart`, etc.). Includes instant visual renderer reloading upon setting adjustments.

### 🦴 Auto Craft Bone Meal & Bone Block
Automatic crafting utilities for farming automation:
* **Auto Craft Bone Meal:** Converts Bones into Bone Meal using the player's 2×2 grid with auto-drop options.
* **Auto Craft Bone Block:** Converts Bone Meal into Bone Blocks using crafting tables. Includes interrupted-crafting safety cutoffs.

### 📍 Chunk Stash
Locate storage chunks while exploring:
* **Supported Blocks:** Chest, Trapped Chest, Barrel, Shulker Box, Hopper, Furnace, Blast Furnace, Smoker, Dropper, Dispenser, and more.
* Saves discovered chunk points automatically for future reference.

### 🧱 Spawner Finder
Scan and locate Mob Spawners in the render distance:
* Highlights active and hidden spawners through walls to assist in cave exploration and farm building.

### 🛶 NoClip Boat
Drive boats through blocks and solid obstacles without getting pushed back by collision physics:
* **Enhanced Vertical Control:** Hold `Jump (Space)` to ascend or `Sprint (Control)` to descend while riding.
* **Anti-Gravity Locking:** Automatically cancels boat gravity and locks vertical velocity to prevent falling into the void.

### 🚫 No Sign GUI
Prevents sign-editing GUIs from opening automatically when placing signs. Optionally logs sign contents and NBT data for debugging.

### 🖐️ Hand View Plus
Customize player hand swing mechanics and animations:
* Override hand swing duration natively to achieve custom swinging speeds or visual effects.

### 👥 Player Online List
Track and filter online players on the current server with customizable chat/hud notifications.

### 💡 Disable AO (Ambient Occlusion)
Completely removes Ambient Occlusion (block shadows) for maximum visual brightness and smooth lighting performance gains.

### 📍 Coordinates
Clean and lightweight HUD overlay displaying real-time coordinates, facing direction, and dimension.

### 🔌 Disconnect Button
Quick disconnect hotkey / button overlay to leave servers instantly during emergency PvP or trap situations.

### 🔱 Get Trident
Automates retrieving Tridents from Vaults in Trial Chambers:
* **Vault Scanner & Camera Lock:** Automatically targets and aims the player's camera towards the nearest Trial Vault while holding a Trial Key.
* **Item Inspection:** Scans the rotating reward preview items inside the Vault's cage in real-time.
* **Auto-Unlock Trigger:** Instantly interacts with the Vault using the Trial Key the exact tick a Trident is displayed in the preview slot.
* **Settings:** Customizable interaction delay (ticks) and optional chat status notifications.

### 🔄 Reconnect
Allows you to quickly reconnect to the server via a custom overlay screen:
* **Singleplayer Guard:** Automatically deactivates and outputs a chat warning (`"Sorry!, this module does not work in singleplayer!"`) if toggled inside a singleplayer world.
* **Delay Disconnect:** Configurable delay in ticks before initiating the disconnection. If the module is manually deactivated before the delay elapses, the disconnection process is fully cancelled.
* **Delay Reconnect:** Configurable countdown in ticks before re-establishing the connection to the target server.
* **Custom Reconnect Screen:** Intercepts vanilla disconnection screens and replaces them with a custom GUI overlay during the countdown.
* **Dynamic Text Indicators:** Displays fully customizable Title, Subtitle, and Actionbar text supporting dynamic placeholders (`{timer}`, `{server-ip}`, `{port}`) and color codes (`&`).

### 🔲 Animate Outline
Animates the block selection outline transition smoothly when moving your crosshair between blocks:
* **Custom Color Palette:** Supports separate opacity & color customization for `Color Fill` and `Color Outline`.
* **Shape Modes:** Supports `Both`, `Lines`, and `Sides` rendering modes.
* **Smooth Animation:** Configurable `Animation Speed` for smooth block-to-block outline transitions.
* **Fade-Out Idle:** Smoothly fades the outline when looking at air.
* **Inside-Block Protection:** Automatically hides the outline when the camera is inside a solid block.
* **Freecam Support:** Can automatically disable rendering while Meteor Client's Freecam is active.

### ⚙️ Config Manager (Centralized Persistence)
AVE Addon includes a dedicated **ConfigManager** system to handle all module configurations seamlessly:
* **Centralized Directory:** Automatically creates and organizes configuration files inside `.minecraft/AVE_Addon/Config/`.
* **Type-Safe JSON Persistence:** Uses structured GSON serialization to ensure module settings, preset configurations, and saved data persist safely across game restarts.
* **Smart I/O Protection:** Built-in I/O debouncing prevents disk/SSD spamming during rapid setting adjustments in the GUI.

---

## 📸 Screenshots

<div align="center">

| **Modified Scoreboard HUD** | **Freecam+ View** |
| :---: | :---: |
| <img src="assets/screenshots/scoreboard.png" alt="Scoreboard Preview" width="400"> | <img src="assets/screenshots/freecam.png" alt="Freecam Preview" width="400"> |

| **Chunk Stash Finder** |                                    **Spawner Finder**                                     |
| :---: |:-----------------------------------------------------------------------------------------:|
| <img src="assets/screenshots/chunkstash.png" alt="ChunkStash Preview" width="400"> | <img src="assets/screenshots/spawnerfinder.png" alt="Spawner Finder Preview" width="400"> |

</div>

---

## 📌 Placeholder Reference Guide (Modified Scoreboard)

### 1. ⚙️ Dynamic Parameterized Placeholders

| Placeholder | Description | Example Usage | Output |
| :--- | :--- | :--- | :--- |
| `%item_count:<item_id>%` | Counts total items in inventory by Minecraft Registry ID. | `%item_count:totem_of_undying%`<br>`%item_count:end_crystal%`<br>`%item_count:obsidian%` | `12`<br>`64`<br>`128` |
| `%module:<module_name>%` | Evaluates if a Meteor Client module is currently active. | `%module:FreecamPlus%`<br>`%module:AntiTrap%`<br>`%module:KillAura%` | `ON`<br>`OFF`<br>`OFF` |

### 2. 👤 Player & Inventory

| Placeholder | Description | Example Output |
| :--- | :--- | :--- |
| `%player%` | Current player account username. | `gamer__caz` |
| `%health%` / `%max_health%` | Current and maximum player health. | `20.0` / `20.0` |
| `%food%` / `%armor%` | Hunger level (0–20) and equipped armor points. | `18` / `20` |
| `%totems%` | Quick shortcut for Totem of Undying count. | `8` |
| `%free_slots%` | Total empty slots in player inventory. | `14` |
| `%selected_item%` (`%selected_item_count%`) | Held main-hand item name and stack count. | `Netherite Sword` (`1`) |
| `%offhand%` | Equipped offhand item name. | `Totem of Undying` |

### 3. 📍 World, Movement & Performance

| Placeholder | Description | Example Output |
| :--- | :--- | :--- |
| `%x%`, `%y%`, `%z%` | Player coordinates. | `15.018`, `189.0`, `-7.927` |
| `%facing%` | Direction player is facing (`NORTH`, `SOUTH`, etc.). | `SOUTH` |
| `%dimension%` / `%biome%` | Current dimension and biome name. | `Overworld` / `plains` |
| `%speed%` | Movement speed in Blocks Per Second (BPS). | `5.4` |
| `%fps%` / `%ping%` | Client FPS and latency to server. | `60` / `45ms` |
| `%server_ip%` / `%online_players%` | Server IP address and total online player count. | `relxmc.com` / `35` |
| `%enabled_modules%` | Number of currently active Meteor Client modules. | `12` |
| `%session_time%` | Playtime duration since login. | `1h 25m` |

### 4. 🎨 Formatters & Conditional Engine

* **Decimal Formatter (`%key:format%`):**
    * `%health:0%` $\rightarrow$ `18` (Integer)
    * `%health:0.0%` $\rightarrow$ `18.5` (1 decimal place)
    * `%speed:0.00%` $\rightarrow$ `7.25` (2 decimal places)
    * `%x:0%` $\rightarrow$ `15` (Rounded coordinate)

* **Conditional Logic Engine (`%if:expression?true_val:false_val%`):**  
  Supported operators: `==`, `!=`, `<`, `>`, `<=`, `>=`
    * **Low HP Warning:** `%if:%health%<10?§c§lWARNING DANGER!:§aSAFE%`
    * **Module Indicator:** `Freecam: %if:%module:FreecamPlus%==ON?§a🟢 Active:§c🔴 Off%`
    * **Totem Alert:** `Totems: %if:%item_count:totem_of_undying%<3?§c§lCRITICAL (%item_count:totem_of_undying%):§a%item_count:totem_of_undying%%`

---

## ⌨️ Default Keybinds

| Action | Default Keybind |
| :--- | :--- |
| **Open Meteor Client** | `Right Shift` |
| **Sprint Freecam** | `Left CTRL` / `Right CTRL` |
| **Ascend Boat / Freecam** | `SPACE` |
| **Descend Boat / Freecam** | `LEFT SHIFT` / `LEFT CTRL` |

---

## 📦 Installation (For Regular Users)

1. Download the latest **AVE Addon `.jar`** from [Releases](https://github.com/Arvie1290/AVE-Addon/releases).
2. Ensure you have installed:
    - **Fabric Loader** (`1.21.11`)
    - **Fabric API** (`1.21.11`)
    - **Meteor Client** (`1.21.11`)
3. Place both `Meteor Client.jar` and `AVE-Addon.jar` inside your `.minecraft/mods` folder.
4. Launch Minecraft using the Fabric profile and enjoy!

---

## 🛠️ Building & Compiling from Source

If you want to compile the addon manually:

1. Clone the repository:
   ```bash
   git clone [https://github.com/Arvie1290/AVE-Addon.git](https://github.com/Arvie1290/AVE-Addon.git)
   cd AVE-Addon
