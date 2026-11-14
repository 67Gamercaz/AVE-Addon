package com.ave.addon.modules.movement;

import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveHandAnimation extends Module {
    public enum Mode {
        Simple,
        Anubis
    }

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Mode> mode = sgGeneral.add(new EnumSetting.Builder<Mode>()
        .name("mode")
        .description("Simple slows and softens swings; Anubis lowers the held item like a viewmodel.")
        .defaultValue(Mode.Simple)
        .build()
    );

    private final Setting<Integer> simpleSwingDuration = sgGeneral.add(new IntSetting.Builder()
        .name("simple-swing-duration")
        .description("Swing duration in ticks for Simple mode. Vanilla is usually 6 ticks.")
        .defaultValue(12)
        .range(8, 30)
        .sliderRange(8, 20)
        .visible(() -> mode.get() == Mode.Simple)
        .build()
    );

    private final Setting<Double> simpleSwingIntensity = sgGeneral.add(new DoubleSetting.Builder()
        .name("simple-swing-intensity")
        .description("Strength of the extra smooth swing movement.")
        .defaultValue(0.65)
        .range(0.1, 1.5)
        .sliderRange(0.1, 1.0)
        .visible(() -> mode.get() == Mode.Simple)
        .build()
    );

    private final Setting<Double> anubisLower = sgGeneral.add(new DoubleSetting.Builder()
        .name("anubis-lower")
        .description("How far the held item is lowered in Anubis mode.")
        .defaultValue(0.28)
        .range(0.05, 0.55)
        .sliderRange(0.05, 0.45)
        .visible(() -> mode.get() == Mode.Anubis)
        .build()
    );

    private final Setting<Double> anubisTilt = sgGeneral.add(new DoubleSetting.Builder()
        .name("anubis-tilt")
        .description("Forward tilt of the held item in Anubis mode.")
        .defaultValue(24.0)
        .range(0.0, 55.0)
        .sliderRange(0.0, 45.0)
        .visible(() -> mode.get() == Mode.Anubis)
        .build()
    );

    public AveHandAnimation(Category category) {
        super(category, "ave-hand-animation", "Simple or lowered Anubis-style first-person hand animation.");
    }

    public Mode getMode() {
        return mode.get();
    }

    public int getSwingDuration() {
        return mode.get() == Mode.Simple ? simpleSwingDuration.get() : 6;
    }

    public void applyTransform(AbstractClientPlayerEntity player, Hand hand, MatrixStack matrices) {
        if (mode.get() != Mode.Anubis) return;

        boolean rightHand = (hand == Hand.MAIN_HAND) == (player.getMainArm() == Arm.RIGHT);
        float side = rightHand ? 1.0f : -1.0f;
        matrices.translate(side * 0.045, -anubisLower.get(), 0.18);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(anubisTilt.get().floatValue()));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -9.0f));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 5.0f));
    }

    public void applySwingTransform(float swingProgress, Arm arm, MatrixStack matrices) {
        float progress = Math.max(0.0f, Math.min(1.0f, swingProgress));
        if (mode.get() != Mode.Simple || progress <= 0.0f) return;

        float side = arm == Arm.RIGHT ? 1.0f : -1.0f;
        float intensity = simpleSwingIntensity.get().floatValue();
        float reach = (float) Math.sin(progress * Math.PI * 0.5);
        float arc = (float) Math.sin(progress * Math.PI);

        // Add a gentle forward sweep and follow-through on top of vanilla's swing.
        matrices.translate(side * 0.075f * reach * intensity, -0.035f * reach * intensity, 0.045f * reach * intensity);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * 13.0f * reach * intensity));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-8.0f * reach * intensity));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 6.0f * arc * intensity));
    }
}
