package com.ave.addon.modules;

import com.ave.addon.utils.PlaceholderResolver;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.scoreboard.*;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;

import java.awt.Desktop;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class ModifiedScoreboard extends Module {
    public enum Preset {
        Preset_1("Preset 1"),
        Preset_2("Preset 2"),
        Preset_3("Preset 3"),
        Preset_4("Preset 4"),
        Preset_5("Preset 5"),
        Preset_6("Preset 6"),
        Preset_7("Preset 7");

        private final String title;
        Preset(String title) { this.title = title; }
        @Override public String toString() { return title; }
    }

    private static class ScoreboardConfig {
        public Map<String, String> headers = new HashMap<>();
        public Map<String, List<String>> lines = new HashMap<>();
    }

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgScoreboard = settings.createGroup("Scoreboard Customization");

    private final ScoreboardConfig config = new ScoreboardConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final AtomicBoolean savePending = new AtomicBoolean(false);

    // --- GENERAL SETTINGS ---
    private final Setting<Preset> activePreset = sgGeneral.add(new EnumSetting.Builder<Preset>()
        .name("preset")
        .description("Select preset configuration slot.")
        .defaultValue(Preset.Preset_1)
        .onChanged(this::onPresetChanged)
        .build()
    );

    // --- SCOREBOARD SETTINGS ---
    private final Setting<String> headerText = sgScoreboard.add(new StringSetting.Builder()
        .name("header")
        .description("Custom text for the scoreboard header (Supports § and #Hex color codes).")
        .defaultValue("§c§lThis is Header!")
        .onChanged(val -> {
            config.headers.put(activePreset.get().name(), val);
            requestSave();
        })
        .build()
    );

    private final Setting<List<String>> scoreboardLines = sgScoreboard.add(new StringListSetting.Builder()
        .name("lines")
        .description("Custom lines (Supports § and #Hex color codes).")
        .defaultValue(List.of("§aLine 1", "§bLine 2"))
        .onChanged(val -> {
            config.lines.put(activePreset.get().name(), new ArrayList<>(val));
            requestSave();
        })
        .build()
    );

    public ModifiedScoreboard(Category category) {
        super(category, "modified-scoreboard", "Allows you to modify the server scoreboard in real-time!");
        initDefaultPresets();
        loadPresetsFromFile();
    }

    @Override
    public void onDeactivate() {
        if (savePending.get()) {
            savePresetsToFile();
        }
    }

    // =========================================================
    // GUI CUSTOM WIDGET (2 TOMBOL DI KIRI BAWAH)
    // =========================================================
    @Override
    public WWidget getWidget(meteordevelopment.meteorclient.gui.GuiTheme theme) {
        WHorizontalList list = theme.horizontalList();

        WButton fetchBtn = list.add(theme.button("Fetch Existing Scoreboard")).widget();
        fetchBtn.action = this::fetchExistingScoreboard;

        WButton guideBtn = list.add(theme.button("Tutorial / Guide")).widget();
        guideBtn.action = this::openTutorialFile;

        return list;
    }

    /**
     * Membuat dan membuka file tutorial di .minecraft/AVE_Addon/modifiedscoreboard_tutorial.txt
     */
    private void openTutorialFile() {
        try {
            File aveDir = new File(mc.runDirectory, "AVE_Addon");
            if (!aveDir.exists() && !aveDir.mkdirs()) {
                warning("Failed to create directory: " + aveDir.getAbsolutePath());
            }

            File tutorialFile = new File(aveDir, "modifiedscoreboard_tutorial.txt");

            String tutorialContent = """
                ================================================================================
                                   AVE ADDON - MODIFIED SCOREBOARD TUTORIAL
                ================================================================================

                [1. COLOR & FORMATTING]
                - Gunakan simbol § untuk warna Vanilla:
                  §0 (Black)  §1 (Dark Blue)  §2 (Dark Green)  §3 (Dark Aqua)
                  §4 (Dark Red)  §5 (Dark Purple)  §6 (Gold)  §7 (Gray)
                  §8 (Dark Gray)  §9 (Blue)  §a (Green)  §b (Aqua)
                  §c (Red)  §d (Light Purple)  §e (Yellow)  §f (White)
                - Formatting Code:
                  §l = Bold (Tebal)          §o = Italic (Miring)
                  §n = Underline (Garis)     §m = Strikethrough
                  §k = Obfuscated (Acak)     §r = Reset Format
                - Hex Color Format:
                  &#RRGGBB (Contoh: &#FF0000 untuk Merah Hex)

                [2. DYNAMIC PARAMETERIZED PLACEHOLDERS]
                - %item_count:<item_id>%
                  Menghitung jumlah item spesifik di inventory berdasarkan Registry ID.
                  Contoh: %item_count:totem_of_undying%, %item_count:end_crystal%, %item_count:obsidian%

                - %module:<module_name>%
                  Mengecek status ON/OFF modul Meteor Client.
                  Contoh: %module:FreecamPlus%, %module:AntiTrap%, %module:KillAura%

                [3. CORE PLACEHOLDERS LIST]
                - Player Stats  : %player%, %health%, %max_health%, %food%, %armor%, %totems%
                - Inventory     : %free_slots%, %selected_item%, %selected_item_count%, %offhand%
                - Coordinates   : %x%, %y%, %z%, %yaw%, %pitch%, %facing%
                - World & Biome : %dimension%, %biome%, %light_level%
                - Speed & Combat: %speed%, %on_ground%, %fall_distance%, %hurt_time%, %attack_cooldown%, %combat%
                - Network & System: %fps%, %ping%, %server_ip%, %server_brand%, %online_players%, %session_time%
                - JVM Memory    : %ram_used%, %ram_total%, %ram_percent%

                [4. NUMBER FORMATTERS (%placeholder:format%)]
                Gunakan titik dua di akhir placeholder untuk memformat desimal/angka:
                - %health:0%      -> Membulatkan HP (Contoh: 20)
                - %health:0.0%    -> 1 desimal (Contoh: 18.5)
                - %speed:0.00%    -> 2 desimal BPS (Contoh: 5.25)
                - %x:0%           -> Membulatkan koordinat X

                [5. CONDITIONAL LOGIC ENGINE (%if:ekspresi?true_val:false_val%)]
                Aturan logika otomatis (Operator: ==, !=, <, >, <=, >=):
                - Warning HP Low  : %if:%health%<10?§c§lDANGER:§aSAFE%
                - Indicator Modul : Freecam: %if:%module:FreecamPlus%==ON?§a🟢 Active:§c🔴 Off%
                - Totem Alert     : Totems: %if:%item_count:totem_of_undying%<3?§c§lCRITICAL:§aSAFE%

                [6. CONTOH COMBINATION SCOREBOARD LINES]
                §c§l=== AVE DASHBOARD ===
                §fPlayer: §a%player%
                §fStatus: %if:%health%<10?§c§lDANGER:§aSAFE%
                §fHP: §c%health:0.0% §f| Totems: §e%totems%
                §fHolding: §e%selected_item% §7(%selected_item_count%)
                §fCoords: §e%x:0%, %y:0%, %z:0% §f(§b%facing%§f)
                §fFreecam: %if:%module:FreecamPlus%==ON?§a🟢:§c🔴%
                §fFPS / Ping: §a%fps% §f| §e%ping%

                ================================================================================
                """;

            try (FileWriter writer = new FileWriter(tutorialFile, StandardCharsets.UTF_8)) {
                writer.write(tutorialContent);
            }

            // Buka file txt secara otomatis (dengan fallback aman untuk AWT Desktop / OS native)
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(tutorialFile);
                info("Opened tutorial file: " + tutorialFile.getAbsolutePath());
            } else {
                Util.getOperatingSystem().open(tutorialFile);
                info("Opened tutorial file via System native: " + tutorialFile.getAbsolutePath());
            }

        } catch (Exception e) {
            error("Failed to create or open tutorial file: " + e.getMessage());
        }
    }

    private void initDefaultPresets() {
        for (Preset p : Preset.values()) {
            config.headers.putIfAbsent(p.name(), "§c§lHeader " + p.toString());
            config.lines.putIfAbsent(p.name(), List.of("§aLine 1 for " + p, "§bLine 2 for " + p));
        }
    }

    private void onPresetChanged(Preset newPreset) {
        String key = newPreset.name();
        if (config.headers.containsKey(key)) {
            headerText.set(config.headers.get(key));
        }
        if (config.lines.containsKey(key)) {
            scoreboardLines.set(new ArrayList<>(config.lines.get(key)));
        }
    }

    // =========================================================
    // I/O & DEBOUNCED SAVE SYSTEM (.minecraft/AVE_Addon/Config)
    // =========================================================
    private File getConfigFile() {
        File configDir = new File(mc.runDirectory, "AVE_Addon/Config");
        if (!configDir.exists()) {
            configDir.mkdirs();
        }
        return new File(configDir, "modified_scoreboard.json");
    }

    private void requestSave() {
        if (savePending.compareAndSet(false, true)) {
            CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS).execute(() -> {
                try {
                    savePresetsToFile();
                } finally {
                    savePending.set(false);
                }
            });
        }
    }

    private synchronized void savePresetsToFile() {
        try {
            File configFile = getConfigFile();
            try (FileWriter writer = new FileWriter(configFile, StandardCharsets.UTF_8)) {
                GSON.toJson(config, writer);
            }
        } catch (Exception e) {
            error("Failed saving scoreboard presets: " + e.getMessage());
        }
    }

    private void loadPresetsFromFile() {
        try {
            File configFile = getConfigFile();
            if (!configFile.exists()) {
                savePresetsToFile();
                return;
            }

            try (FileReader reader = new FileReader(configFile, StandardCharsets.UTF_8)) {
                ScoreboardConfig loadedConfig = GSON.fromJson(reader, ScoreboardConfig.class);
                if (loadedConfig != null) {
                    if (loadedConfig.headers != null) config.headers.putAll(loadedConfig.headers);
                    if (loadedConfig.lines != null) config.lines.putAll(loadedConfig.lines);

                    initDefaultPresets();
                    onPresetChanged(activePreset.get());
                }
            }
        } catch (Exception e) {
            error("Failed loading scoreboard presets: " + e.getMessage());
        }
    }

    /**
     * Copy server-side active scoreboard title and colored lines into module settings
     */
    private void fetchExistingScoreboard() {
        if (mc.world == null) {
            warning("You must be in a world/server to fetch the scoreboard!");
            return;
        }

        Scoreboard scoreboard = mc.world.getScoreboard();
        ScoreboardObjective objective = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);

        if (objective == null) {
            warning("No active sidebar scoreboard found on current server!");
            return;
        }

        // 1. Fetch Colored Header Title
        Text headerComponent = objective.getDisplayName();
        headerText.set(formatTextWithCodes(headerComponent));

        // 2. Fetch Entries & Sorting Fallback
        List<ScoreboardEntry> entries = new ArrayList<>(scoreboard.getScoreboardEntries(objective));
        entries.sort((a, b) -> {
            int scoreCompare = Integer.compare(b.value(), a.value());
            if (scoreCompare != 0) return scoreCompare;
            return a.owner().compareTo(b.owner());
        });

        List<String> fetchedLines = new ArrayList<>();

        for (ScoreboardEntry entry : entries) {
            String entryOwner = entry.owner();
            Team team = scoreboard.getScoreHolderTeam(entryOwner);

            Text lineComponent;
            if (team != null) {
                net.minecraft.text.MutableText fullText = Text.empty();
                fullText.append(team.getPrefix());
                fullText.append(Text.literal(entryOwner));
                fullText.append(team.getSuffix());
                lineComponent = fullText;
            } else {
                lineComponent = Text.literal(entryOwner);
            }

            String formattedLine = formatTextWithCodes(lineComponent);

            if (!formattedLine.trim().isEmpty() && !entryOwner.startsWith("#")) {
                fetchedLines.add(formattedLine);
            }
        }

        if (!fetchedLines.isEmpty()) {
            scoreboardLines.set(fetchedLines);
            requestSave();
            info("Successfully fetched active server scoreboard with full styling & colors!");
        } else {
            info("Fetched title, but no line entries were found.");
        }
    }

    /**
     * Convert Text Component ke String ber-simbol § dan &# Hex
     */
    private String formatTextWithCodes(Text text) {
        if (text == null) return "";

        StringBuilder sb = new StringBuilder();

        text.visit((style, literal) -> {
            if (style.getColor() != null) {
                String colorName = style.getColor().getName();
                Formatting formatting = Formatting.byName(colorName);
                if (formatting != null) {
                    sb.append("§").append(formatting.getCode());
                } else if (colorName.startsWith("#")) {
                    sb.append("&#").append(colorName.substring(1));
                } else {
                    sb.append("&#").append(colorName);
                }
            } else {
                if (sb.length() > 0 && !sb.toString().endsWith("§r")) {
                    sb.append("§r");
                }
            }

            if (style.isBold()) sb.append("§l");
            if (style.isItalic()) sb.append("§o");
            if (style.isUnderlined()) sb.append("§n");
            if (style.isStrikethrough()) sb.append("§m");
            if (style.isObfuscated()) sb.append("§k");

            sb.append(literal);
            return Optional.empty();
        }, Style.EMPTY);

        return sb.toString();
    }

    public String getCustomHeader() {
        return PlaceholderResolver.parse(headerText.get());
    }

    public List<String> getCustomLines() {
        List<String> rawLines = scoreboardLines.get();
        List<String> parsedLines = new ArrayList<>(rawLines.size());
        for (String line : rawLines) {
            parsedLines.add(PlaceholderResolver.parse(line));
        }
        return parsedLines;
    }
}
