package com.ave.addon.modules.movement;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveHandSpeed extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> swingDuration = sgGeneral.add(new IntSetting.Builder()
        .name("swing-duration")
        .description("Hand swing animation duration in ticks. Vanilla default = 6.")
        .defaultValue(6)
        .min(1)
        .sliderMin(1)
        .sliderMax(100)
        .max(676767)
        .build()
    );

    public AveHandSpeed(Category category) {
        super(category, "ave-hand-speed", "Slow down or speed up your hand swing animation duration smoothly!");
    }

    // Getter yang dipanggil oleh LivingEntityMixin
    public int getSwingDuration() {
        return swingDuration.get();
    }
}
