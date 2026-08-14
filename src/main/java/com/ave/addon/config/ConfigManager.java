package com.ave.addon.config;

import com.google.gson.*;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.MinecraftClient;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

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
     * Export preset modul ke file .json dengan opsi activeOnly & anonymous
     */
    public static boolean exportPreset(String fileName, boolean activeOnly, boolean anonymous) {
        if (!fileName.endsWith(".json")) fileName += ".json";

        try {
            if (!CONFIG_DIR.exists()) CONFIG_DIR.mkdirs();

            File targetFile = new File(CONFIG_DIR, fileName);
            JsonObject root = new JsonObject();

            // 1. Metadata Header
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

            // Filter & Sort modul AVE (A-Z)
            List<Module> aveModules = Modules.get().getAll().stream()
                .filter(m -> m.getClass().getName().startsWith("com.ave.addon"))
                .filter(m -> !activeOnly || m.isActive())
                .sorted(Comparator.comparing(m -> m.name))
                .toList();

            for (Module module : aveModules) {
                JsonObject moduleData = new JsonObject();
                moduleData.addProperty("active", module.isActive());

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

            // Summary Info di Chat
            long fileSizeKb = Math.max(1, targetFile.length() / 1024);
            ChatUtils.info("§7[§cAVE§7] Exported: §e" + targetFile.getName() + (anonymous ? " §8(Anonymous)" : ""));
            ChatUtils.info("§7 - §a" + totalModulesCount.get() + " §7modules | §a" + totalSettingsCount.get() + " §7settings | §e" + fileSizeKb + " KB");

            return true;
        } catch (Exception e) {
            ChatUtils.error("§7[§cAVE§7] Gagal export preset: " + e.getMessage());
            return false;
        }
    }

    public static boolean exportPreset(String fileName) {
        return exportPreset(fileName, false, false);
    }

    /**
     * Import preset modul dari file .json
     */
    public static boolean importPreset(String fileName) {
        // Gunakan variable terpisah agar aman untuk Lambda (effectively final)
        final String targetFileName = fileName.endsWith(".json") ? fileName : fileName + ".json";
        File targetFile = new File(CONFIG_DIR, targetFileName);

        if (!targetFile.exists()) {
            ChatUtils.error("§7[§cAVE§7] File §e" + targetFileName + " §ctidak ditemukan!");
            return false;
        }

        try (Reader reader = new InputStreamReader(new FileInputStream(targetFile), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();

            // Strict Header Validation
            if (!root.has("addon") || !root.get("addon").getAsString().equals(ADDON_ID)) {
                ChatUtils.error("§7[§cAVE§7] Import ditolak! File ini bukan preset valid " + ADDON_ID);
                return false;
            }

            if (!root.has("version") || !root.has("modules")) {
                ChatUtils.error("§7[§cAVE§7] File preset rusak/metadata tidak lengkap!");
                return false;
            }

            int configVersion = root.has("config-version") ? root.get("config-version").getAsInt() : 1;
            String author = root.has("author") ? root.get("author").getAsString() : "Anonymous";

            // Buat Backup otomatis sebelum impor ditimpa
            createAutoBackup(targetFile);

            JsonObject modulesJson = root.getAsJsonObject("modules");

            // Jalankan impor langsung di Main Thread Minecraft agar aman & tidak error scope
            MinecraftClient.getInstance().execute(() -> {
                int loadedModules = 0;
                int loadedSettings = 0;
                int skippedSettings = 0;

                for (Module module : Modules.get().getAll()) {
                    if (module.getClass().getName().startsWith("com.ave.addon") && modulesJson.has(module.name)) {
                        JsonObject moduleData = modulesJson.getAsJsonObject(module.name);

                        if (configVersion == 1) {
                            // Safe Toggle Handling
                            if (moduleData.has("active")) {
                                boolean shouldBeActive = moduleData.get("active").getAsBoolean();
                                if (module.isActive() != shouldBeActive) {
                                    module.toggle();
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

                // Baris ini sekarang membaca targetFileName & variabel count dengan aman tanpa error merah
                ChatUtils.info("§7[§cAVE§7] Preset §e" + targetFileName + " §7(by §b" + author + "§7) §aberhasil di-import!");
                ChatUtils.info("§7 - Imported §a" + loadedModules + " §7modules | Loaded §a" + loadedSettings + " §7settings | Skipped §c" + skippedSettings + " §7unknown settings");
            });

            return true;
        } catch (Exception e) {
            ChatUtils.error("§7[§cAVE§7] Gagal import preset: " + e.getMessage());
            return false;
        }
    }

    /**
     * Mendapatkan daftar semua file preset yang tersedia di folder Config
     */
    public static List<String> getAvailablePresets() {
        if (!CONFIG_DIR.exists()) return Collections.emptyList();

        File[] files = CONFIG_DIR.listFiles((dir, name) -> name.endsWith(".json"));
        if (files == null) return Collections.emptyList();

        return Arrays.stream(files)
            .map(File::getName)
            .sorted()
            .toList();
    }

    /**
     * Serialisasi fleksibel untuk menyimpan SEMUA jenis Setting Meteor Client ke JSON
     */
    @SuppressWarnings("unchecked")
    private static void addSettingToJson(JsonObject json, Setting setting) {
        Object val = setting.get();
        if (val == null) return;

        if (val instanceof Boolean b) {
            json.addProperty(setting.name, b);
        } else if (val instanceof Number n) {
            json.addProperty(setting.name, n);
        } else if (val instanceof Enum<?> e) {
            json.addProperty(setting.name, e.name());
        } else if (val instanceof SettingColor color) {
            JsonObject colorJson = new JsonObject();
            colorJson.addProperty("r", color.r);
            colorJson.addProperty("g", color.g);
            colorJson.addProperty("b", color.b);
            colorJson.addProperty("a", color.a);
            json.add(setting.name, colorJson);
        } else if (val instanceof Color color) {
            JsonObject colorJson = new JsonObject();
            colorJson.addProperty("r", color.r);
            colorJson.addProperty("g", color.g);
            colorJson.addProperty("b", color.b);
            colorJson.addProperty("a", color.a);
            json.add(setting.name, colorJson);
        } else if (val instanceof Collection<?> collection) {
            JsonArray array = new JsonArray();
            for (Object item : collection) {
                if (item instanceof Enum<?> e) array.add(e.name());
                else array.add(item.toString());
            }
            json.add(setting.name, array);
        } else if (val instanceof Keybind keybind) {
            json.addProperty(setting.name, keybind.toString());
        } else {
            json.addProperty(setting.name, val.toString());
        }
    }

    /**
     * Deserialisasi presisi untuk memuat kembali data JSON ke Setting Modul
     */
    @SuppressWarnings("unchecked")
    private static boolean parseSettingFromJson(Module module, Setting setting, JsonElement element) {
        try {
            boolean result = false;

            if (element.isJsonPrimitive()) {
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

                    // Keybind Support
                    if (setting.get() instanceof Keybind) {
                        result = setting.parse(strVal);
                    }
                    // Enum Support
                    else if (setting.get() instanceof Enum) {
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
                // Parsing Color Objects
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
            } else if (element.isJsonArray() && setting.get() instanceof Collection) {
                // Parsing Collection / List Settings
                JsonArray array = element.getAsJsonArray();
                List<String> strList = new ArrayList<>();
                for (JsonElement item : array) {
                    strList.add(item.getAsString());
                }
                result = setting.parse(String.join(",", strList));
            } else {
                result = setting.parse(element.toString());
            }

            // Trigger event listener internal agar UI/System Meteor membaca perubahan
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
            if (!BACKUP_DIR.exists()) BACKUP_DIR.mkdirs();
            String timestamp = LocalDateTime.now().format(FILE_DATE_FORMATTER);
            File backupFile = new File(BACKUP_DIR, "backup-" + timestamp + "-" + targetFile.getName());
            Files.copy(targetFile.toPath(), backupFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception ignored) {}
    }
}
