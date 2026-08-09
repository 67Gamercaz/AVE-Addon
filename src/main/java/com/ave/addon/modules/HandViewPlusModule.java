package com.ave.addon.modules;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class HandViewPlusModule extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> swingDuration = sgGeneral.add(new IntSetting.Builder()
        .name("swing-duration")
        .description("Hand swing animation duration in ticks. Vanilla default = 6.")
        .defaultValue(6)
        .min(1)
        .sliderMin(1)
        .sliderMax(100)
        .max(6767)
        .build()
    );

    public HandViewPlusModule(Category category) {
        super(category, "hand-view+", "Slow down your hand animation duration smoothly!");
    }

    // Getter yang dipanggil oleh LivingEntityMixin
    public int getSwingDuration() {
        return swingDuration.get();
    }
}
