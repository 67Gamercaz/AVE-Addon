package com.ave.addon.modules.rendering;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveDisableAO extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    // --- CONFIGURATION SETTINGS ---

    private final Setting<Boolean> autoReload = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-reload-world")
        .description("Automatically reloads world renderers/chunks when toggled to immediately show changes.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> overrideVanillaOption = sgGeneral.add(new BoolSetting.Builder()
        .name("override-vanilla-setting")
        .description("Forces Minecraft's native Smooth Lighting option to OFF while active.")
        .defaultValue(true)
        .build()
    );

    // Menyimpan state awal sebagai boolean
    private boolean previousAoState = false;

    public AveDisableAO(Category category) {
        super(category, "ave-disable-ao", "Completely disables Ambient Occlusion (Smooth Lighting) for max visibility & performance.");
    }

    @Override
    public void onActivate() {
        if (mc.options != null) {
            // Simpan opsi Smooth Lighting bawaan player
            previousAoState = mc.options.getAo().getValue();

            if (overrideVanillaOption.get()) {
                // Set Smooth Lighting ke FALSE (OFF)
                mc.options.getAo().setValue(false);
            }
        }

        reloadWorldRenderer();
    }

    @Override
    public void onDeactivate() {
        if (mc.options != null && overrideVanillaOption.get()) {
            // Kembalikan ke settingan awal player (true/false)
            mc.options.getAo().setValue(previousAoState);
        }

        reloadWorldRenderer();
    }

    private void reloadWorldRenderer() {
        if (autoReload.get() && mc.worldRenderer != null) {
            mc.worldRenderer.reload();
        }
    }
}
