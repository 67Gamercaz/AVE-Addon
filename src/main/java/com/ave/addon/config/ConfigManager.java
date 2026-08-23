package com.ave.addon.config;

import com.google.gson.*;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@SuppressWarnings({"rawtypes", "unchecked", "unused"})
public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final DateTimeFormatter FILE_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm-ss");

    public static final File AVE_DIR = new File(MinecraftClient.getInstance().runDirectory, "AVE_Addon");
    public static final File CONFIG_DIR = new File(AVE_DIR, "Config");
    public static final File BACKUP_DIR = new File(CONFIG_DIR, "Backups");

    public static final int CURRENT_CONFIG_VERSION = 1;
    public static final String ADDON_ID = "AVE-Addon";
    public static final String ADDON_VERSION = "0.1.1";
    public static final String MC_VERSION = "1.21.11";
    public static final String DEFAULT_AUTHOR = "gamercaz";

    /**
     * Export module presets to a JSON file with activeOnly & anonymous options.
     */
    public static boolean exportPreset(String fileName, boolean activeOnly, boolean anonymous) {
        if (!fileName.endsWith(".json")) fileName += ".json";

        try {
            if (!CONFIG_DIR.exists() && !CONFIG_DIR.mkdirs()) {
                ChatUtils.error("§7[§cAVE§7] Failed to create config directory!");
                return false;
            }

            File targetFile = new File(CONFIG_DIR, fileName);
            JsonObject root = new JsonObject();

            // Metadata Header
            root.addProperty("addon", ADDON_ID);

            if (!anonymous) {
                root.addProperty("author", DEFAULT_AUTHOR);
            }

            root.addProperty("version", ADDON_VERSION);
            root.addProperty("config-version", CURRENT_CONFIG_VERSION);
            root.addProperty("minecraft", MC_VERSION);
            root.addProperty("created", LocalDateTime.now().format(ISO_FORMATTER));

            JsonObject modulesJson = new JsonObject();
            AtomicInteger totalModulesCount = new AtomicInteger(0);
            AtomicInteger totalSettingsCount = new AtomicInteger(0);

            // Filter & Sort AVE Modules (A-Z)
            List<Module> aveModules = Modules.get().getAll().stream()
                .filter(m -> m.getClass().getName().startsWith("com.ave.addon"))
                .filter(m -> !activeOnly || m.isActive())
                .sorted(Comparator.comparing(m -> m.name))
                .toList();

            for (Module module : aveModules) {
                JsonObject moduleData = new JsonObject();
                moduleData.addProperty("active", module.isActive());

                // EXPORT DETIL KONTROL/KEYBIND
                if (module.keybind != null) {
                    JsonObject kbJson = new JsonObject();
                    kbJson.addProperty("isKey", module.keybind.isKey());
                    kbJson.addProperty("value", module.keybind.getValue());
                    kbJson.addProperty("str", module.keybind.toString());
                    moduleData.add("keybind", kbJson);
                }
                moduleData.addProperty("toggleOnBindRelease", module.toggleOnBindRelease);

                JsonObject settingsJson = new JsonObject();

                module.settings.forEach(group -> group.forEach(setting -> {
                    if (setting.get() != null) {
                        addSettingToJson(settingsJson, setting);
                        totalSettingsCount.incrementAndGet();
                    }
                }));

                moduleData.add("settings", settingsJson);
                modulesJson.add(module.name, moduleData);
                totalModulesCount.incrementAndGet();
            }

            root.add("modules", modulesJson);

            try (Writer writer = new OutputStreamWriter(new FileOutputStream(targetFile), StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
            }

            long fileSizeKb = Math.max(1, targetFile.length() / 1024);
            ChatUtils.info("§7[§cAVE§7] Exported: §e" + targetFile.getName() + (anonymous ? " §8(Anonymous)" : ""));
            ChatUtils.info("§7 - §a" + totalModulesCount.get() + " §7modules | §a" + totalSettingsCount.get() + " §7settings | §e" + fileSizeKb + " KB");

            return true;
        } catch (Exception e) {
            ChatUtils.error("§7[§cAVE§7] Failed to export preset: " + e.getMessage());
            return false;
        }
    }

    public static boolean exportPreset(String fileName) {
        return exportPreset(fileName, false, false);
    }

    /**
     * Import module preset from JSON file with optional flags (e.g., --no-keybinds).
     */
    public static boolean importPreset(String fileName, boolean noKeybinds) {
        final String targetFileName = fileName.endsWith(".json") ? fileName : fileName + ".json";
        File targetFile = new File(CONFIG_DIR, targetFileName);

        if (!targetFile.exists()) {
            ChatUtils.error("§7[§cAVE§7] File §e" + targetFileName + " §cnot found!");
            return false;
        }

        try (Reader reader = new InputStreamReader(new FileInputStream(targetFile), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();

            if (!root.has("addon") || !root.get("addon").getAsString().equals(ADDON_ID)) {
                ChatUtils.error("§7[§cAVE§7] Import rejected! File is not a valid preset for " + ADDON_ID);
                return false;
            }

            if (!root.has("version") || !root.has("modules")) {
                ChatUtils.error("§7[§cAVE§7] Preset file corrupted or missing metadata!");
                return false;
            }

            int configVersion = root.has("config-version") ? root.get("config-version").getAsInt() : 1;
            String author = root.has("author") ? root.get("author").getAsString() : "Anonymous";

            createAutoBackup(targetFile);

            JsonObject modulesJson = root.getAsJsonObject("modules");

            MinecraftClient.getInstance().execute(() -> {
                int loadedModules = 0;
                int loadedSettings = 0;
                int skippedSettings = 0;

                for (Module module : Modules.get().getAll()) {
                    if (module.getClass().getName().startsWith("com.ave.addon") && modulesJson.has(module.name)) {
                        JsonObject moduleData = modulesJson.getAsJsonObject(module.name);

                        if (configVersion == 1) {
                            if (moduleData.has("active")) {
                                boolean shouldBeActive = moduleData.get("active").getAsBoolean();
                                if (module.isActive() != shouldBeActive) {
                                    module.toggle();
                                }
                            }

                            if (moduleData.has("toggleOnBindRelease")) {
                                module.toggleOnBindRelease = moduleData.get("toggleOnBindRelease").getAsBoolean();
                            }

                            // IMPORT SEMUA KONTROL / KEYBIND
                            if (noKeybinds) {
                                if (module.keybind != null) {
                                    module.keybind.set(false, -1, 0); // Force NONE
                                }
                            } else if (moduleData.has("keybind") && module.keybind != null) {
                                JsonElement kbElement = moduleData.get("keybind");
                                if (kbElement.isJsonObject()) {
                                    JsonObject kbObj = kbElement.getAsJsonObject();
                                    boolean isKey = kbObj.has("isKey") && kbObj.get("isKey").getAsBoolean();
                                    int value = kbObj.has("value") ? kbObj.get("value").getAsInt() : -1;

                                    module.keybind.set(isKey, value, 0);
                                } else if (kbElement.isJsonPrimitive()) {
                                    // Backward Compatibility untuk format lama (String / Integer)
                                    try {
                                        int val = Integer.parseInt(kbElement.getAsString());
                                        module.keybind.set(true, val, 0);
                                    } catch (Exception ignored) {
                                        module.keybind.set(false, -1, 0);
                                    }
                                }
                            }

                            if (moduleData.has("settings")) {
                                JsonObject settingsJson = moduleData.getAsJsonObject("settings");

                                for (SettingGroup group : module.settings) {
                                    for (Setting setting : group) {
                                        if (settingsJson.has(setting.name)) {
                                            boolean success = parseSettingFromJson(module, setting, settingsJson.get(setting.name));
                                            if (success) {
                                                loadedSettings++;
                                            } else {
                                                skippedSettings++;
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        loadedModules++;
                    }
                }

                ChatUtils.info("§7[§cAVE§7] Preset §e" + targetFileName + " §7(by §b" + author + "§7) §asuccessfully imported!" + (noKeybinds ? " §8[--no-keybinds active]" : ""));
                ChatUtils.info("§7 - Imported §a" + loadedModules + " §7modules | Loaded §a" + loadedSettings + " §7settings | Skipped §c" + skippedSettings + " §7unknown settings");
            });

            return true;
        } catch (Exception e) {
            ChatUtils.error("§7[§cAVE§7] Failed to import preset: " + e.getMessage());
            return false;
        }
    }

    public static boolean importPreset(String rawInput) {
        boolean noKeybinds = rawInput.contains("--no-keybinds");
        return importPreset(rawInput, noKeybinds);
    }

    public static List<String> getAvailablePresets() {
        if (!CONFIG_DIR.exists()) return Collections.emptyList();

        File[] files = CONFIG_DIR.listFiles((dir, name) -> name.endsWith(".json"));
        if (files == null) return Collections.emptyList();

        return Arrays.stream(files)
            .map(File::getName)
            .sorted()
            .toList();
    }

    private static void addSettingToJson(JsonObject json, Setting setting) {
        Object val = setting.get();
        if (val == null) return;

        switch (val) {
            case Boolean b -> json.addProperty(setting.name, b);
            case Number n -> json.addProperty(setting.name, n);
            case Enum<?> e -> json.addProperty(setting.name, e.name());
            case SettingColor color -> {
                JsonObject colorJson = new JsonObject();
                colorJson.addProperty("r", color.r);
                colorJson.addProperty("g", color.g);
                colorJson.addProperty("b", color.b);
                colorJson.addProperty("a", color.a);
                json.add(setting.name, colorJson);
            }
            case Color color -> {
                JsonObject colorJson = new JsonObject();
                colorJson.addProperty("r", color.r);
                colorJson.addProperty("g", color.g);
                colorJson.addProperty("b", color.b);
                colorJson.addProperty("a", color.a);
                json.add(setting.name, colorJson);
            }
            case Block block -> json.addProperty(setting.name, Registries.BLOCK.getId(block).toString());
            case Item item -> json.addProperty(setting.name, Registries.ITEM.getId(item).toString());
            case EntityType<?> entityType -> json.addProperty(setting.name, Registries.ENTITY_TYPE.getId(entityType).toString());
            case Collection<?> collection -> {
                JsonArray array = new JsonArray();
                for (Object item : collection) {
                    switch (item) {
                        case Block block -> array.add(Registries.BLOCK.getId(block).toString());
                        case Item itemObj -> array.add(Registries.ITEM.getId(itemObj).toString());
                        case EntityType<?> entityType -> array.add(Registries.ENTITY_TYPE.getId(entityType).toString());
                        case Enum<?> e -> array.add(e.name());
                        case null, default -> array.add(item != null ? item.toString() : "");
                    }
                }
                json.add(setting.name, array);
            }
            case Keybind keybind -> {
                JsonObject kbJson = new JsonObject();
                kbJson.addProperty("isKey", keybind.isKey());
                kbJson.addProperty("value", keybind.getValue());
                json.add(setting.name, kbJson);
            }
            default -> json.addProperty(setting.name, val.toString());
        }
    }

    private static boolean parseSettingFromJson(Module module, Setting setting, JsonElement element) {
        try {
            boolean result = false;

            if (element.isJsonObject() && setting.get() instanceof Keybind keybind) {
                JsonObject kbObj = element.getAsJsonObject();
                boolean isKey = kbObj.has("isKey") && kbObj.get("isKey").getAsBoolean();
                int value = kbObj.has("value") ? kbObj.get("value").getAsInt() : -1;
                keybind.set(isKey, value, 0);
                result = true;
            } else if (element.isJsonPrimitive()) {
                JsonPrimitive primitive = element.getAsJsonPrimitive();

                if (primitive.isBoolean() && setting.get() instanceof Boolean) {
                    setting.set(primitive.getAsBoolean());
                    result = true;
                } else if (primitive.isNumber()) {
                    if (setting.get() instanceof Double) {
                        setting.set(primitive.getAsDouble());
                        result = true;
                    } else if (setting.get() instanceof Integer) {
                        setting.set(primitive.getAsInt());
                        result = true;
                    } else if (setting.get() instanceof Float) {
                        setting.set(primitive.getAsFloat());
                        result = true;
                    }
                } else if (primitive.isString()) {
                    String strVal = primitive.getAsString();

                    if (setting.get() instanceof Keybind) {
                        result = setting.parse(strVal);
                    } else if (setting.get() instanceof Block) {
                        Block block = Registries.BLOCK.get(Identifier.of(strVal));
                        setting.set(block);
                        result = true;
                    } else if (setting.get() instanceof Item) {
                        Item item = Registries.ITEM.get(Identifier.of(strVal));
                        setting.set(item);
                        result = true;
                    } else if (setting.get() instanceof EntityType) {
                        EntityType<?> entityType = Registries.ENTITY_TYPE.get(Identifier.of(strVal));
                        setting.set(entityType);
                        result = true;
                    } else if (setting.get() instanceof Enum) {
                        for (Object enumConstant : setting.get().getClass().getEnumConstants()) {
                            if (((Enum<?>) enumConstant).name().equalsIgnoreCase(strVal)) {
                                setting.set(enumConstant);
                                result = true;
                                break;
                            }
                        }
                    } else {
                        result = setting.parse(strVal);
                    }
                }
            } else if (element.isJsonObject() && (setting.get() instanceof SettingColor || setting.get() instanceof Color)) {
                JsonObject cObj = element.getAsJsonObject();
                int r = cObj.has("r") ? cObj.get("r").getAsInt() : 255;
                int g = cObj.has("g") ? cObj.get("g").getAsInt() : 255;
                int b = cObj.has("b") ? cObj.get("b").getAsInt() : 255;
                int a = cObj.has("a") ? cObj.get("a").getAsInt() : 255;

                if (setting.get() instanceof SettingColor color) {
                    color.set(r, g, b, a);
                    result = true;
                } else if (setting.get() instanceof Color color) {
                    color.set(r, g, b, a);
                    result = true;
                }
            } else if (element.isJsonArray() && setting.get() != null && setting.get() instanceof Collection) {
                JsonArray array = element.getAsJsonArray();
                List<String> strList = new ArrayList<>();
                for (JsonElement item : array) {
                    if (!item.isJsonNull()) {
                        strList.add(item.getAsString());
                    }
                }
                result = setting.parse(String.join(",", strList));
            } else {
                result = setting.parse(element.toString());
            }

            if (result) {
                setting.onChanged();
            }

            return result;
        } catch (Exception e) {
            ChatUtils.warning("§7[§cAVE§7] §cFailed loading setting: §e" + module.name + " §7-> §f" + setting.name);
            return false;
        }
    }

    private static void createAutoBackup(File targetFile) {
        try {
            if (!BACKUP_DIR.exists() && !BACKUP_DIR.mkdirs()) return;
            String timestamp = LocalDateTime.now().format(FILE_DATE_FORMATTER);
            File backupFile = new File(BACKUP_DIR, "backup-" + timestamp + "-" + targetFile.getName());
            Files.copy(targetFile.toPath(), backupFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception ignored) {}
    }
}
