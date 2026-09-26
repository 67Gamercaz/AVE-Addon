package com.ave.addon.modules.deprecated;

/*
 * ==============================================================================================
 * ⚠️ DEPRECATED / UNUSED MODULE: KeyResolutionOverride
 * ==============================================================================================
 * STATUS : Unused & Disabled (Commented out in entrypoint AVEAddon.java)
 * TARGET : Fabric 1.21.11 / Meteor Client 1.21.11
 *
 * REASON FOR DEPRECATION:
 * This standalone key resolution override module is currently broken/unstable on Fabric 1.21.11.
 *
 * NOTE FOR DEVELOPERS:
 * - Do NOT register this module in ave addon entrypoint unless fully refactored and fixed.
 * - This file is preserved in the repository strictly as a reference for future refactoring.
 * ==============================================================================================
 */

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

import java.util.ArrayList;
import java.util.List;

@Deprecated
@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveKeyResolutionOverride extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    public enum Mode {
        SINGLE("Single Key"),
        PRESET("Preset Key"),
        MULTIPLE("Multiple Custom Keys");

        private final String title;

        Mode(String title) {
            this.title = title;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    public enum PresetKeys {
        METEOR_OPEN_GUI("key.meteor-client.open-gui", "Meteor Open GUI Key"),
        MINECRAFT_FORWARD("key.forward", "Minecraft Walk Forward"),
        MINECRAFT_BACK("key.back", "Minecraft Walk Back"),
        MINECRAFT_USE("key.use", "Minecraft Use / Right Click");

        public final String key;
        public final String title;

        PresetKeys(String key, String title) {
            this.key = key;
            this.title = title;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    public final Setting<Mode> mode = sgGeneral.add(new EnumSetting.Builder<Mode>()
        .name("mode")
        .description("Select the method for target key resolution selection.")
        .defaultValue(Mode.PRESET)
        .build()
    );

    // Preset Mode
    public final Setting<PresetKeys> targetKeyPreset = sgGeneral.add(new EnumSetting.Builder<PresetKeys>()
        .name("target-preset")
        .description("Select the target key code from the preset list.")
        .defaultValue(PresetKeys.METEOR_OPEN_GUI)
        .visible(() -> mode.get() == Mode.PRESET)
        .build()
    );

    // Single Custom Mode
    public final Setting<String> customTargetKey = sgGeneral.add(new StringSetting.Builder()
        .name("custom-target-key")
        .description("Manually enter a single target translation key.")
        .defaultValue("key.meteor-client.open-gui")
        .visible(() -> mode.get() == Mode.SINGLE)
        .build()
    );

    public final Setting<String> modifiedKey = sgGeneral.add(new StringSetting.Builder()
        .name("modified-key-resolution")
        .description("Replacement key resolution for single/preset mode.")
        .defaultValue("key.alah.indonesia")
        .visible(() -> mode.get() != Mode.MULTIPLE)
        .build()
    );

    // Multiple Custom Mode (Format: originalKey:replacementKey)
    public final Setting<List<String>> customKeyList = sgGeneral.add(new StringListSetting.Builder()
        .name("multiple-custom-keys")
        .description("Add multiple entries with format 'originalKey:replacementKey'.")
        .defaultValue(new ArrayList<>(List.of(
            "key.meteor-client.open-gui:key.alah.indonesia",
            "key.forward:key.custom.forward"
        )))
        .visible(() -> mode.get() == Mode.MULTIPLE)
        .build()
    );

    public final Setting<Boolean> debugKeyResolution = sgGeneral.add(new BoolSetting.Builder()
        .name("debug-key-resolution")
        .description("Shows chat notification when a key resolution is detected and modified.")
        .defaultValue(false)
        .build()
    );

    public AveKeyResolutionOverride(Category category) {
        super(category, "ave-key-resolution-override", "Overrides key resolution and keybind names for spoofing or bypassing checks.");
    }

    @Override
    public WWidget getWidget(GuiTheme theme) {
        WButton fetchButton = theme.button("Fetch Client Keybinds");
        fetchButton.action = this::fetchClientKeybinds;

        return fetchButton;
    }

    private void fetchClientKeybinds() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options == null || mc.options.allKeys == null) {
            ChatUtils.error("Game options are not loaded yet!");
            return;
        }

        List<String> currentList = new ArrayList<>(customKeyList.get());
        int addedCount = 0;

        // 1. Fetch keybinds translation key dari Vanilla & Fabric mods
        for (KeyBinding keyBinding : mc.options.allKeys) {
            String key = keyBinding.getBoundKeyTranslationKey();
            if (addKeyToList(key, currentList)) {
                addedCount++;
            }
        }

        // 2. Fetch keybinds yang terdaftar di Meteor Client modules
        if (Modules.get() != null) {
            for (Module module : Modules.get().getAll()) {
                if (module.keybind.isSet()) {
                    String meteorKey = "key.meteor-client." + module.name;
                    if (addKeyToList(meteorKey, currentList)) {
                        addedCount++;
                    }
                }
            }
        }

        customKeyList.set(currentList);
        ChatUtils.info(String.format("Successfully fetched and added %d client & mod keybinds to the list!", addedCount));
    }

    private boolean addKeyToList(String key, List<String> list) {
        if (key == null || key.isEmpty()) return false;
        String newEntry = key + ":key.alah.indonesia";
        boolean exists = list.stream().anyMatch(entry -> entry.startsWith(key + ":"));
        if (!exists) {
            list.add(newEntry);
            return true;
        }
        return false;
    }

    public String getOverride(String translationKey) {
        if (!isActive()) return null;

        // Mode Multiple Custom Keys
        if (mode.get() == Mode.MULTIPLE) {
            for (String entry : customKeyList.get()) {
                if (entry.contains(":")) {
                    String[] split = entry.split(":", 2);
                    String target = split[0].trim();
                    String replacement = split[1].trim();

                    if (target.equalsIgnoreCase(translationKey)) {
                        return replacement;
                    }
                }
            }
            return null;
        }

        // Mode Single / Preset
        String target = (mode.get() == Mode.SINGLE) ? customTargetKey.get() : targetKeyPreset.get().key;
        if (target != null && target.equalsIgnoreCase(translationKey)) {
            return modifiedKey.get();
        }

        return null;
    }
}
