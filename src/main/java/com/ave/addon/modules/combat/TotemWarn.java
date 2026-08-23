package com.ave.addon.modules.combat;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class TotemWarn extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgTotemHUD = settings.createGroup("Totem HUD Configuration");
    private final SettingGroup sgWarnHUD = settings.createGroup("Warn HUD Configuration");

    // General Settings
    private final Setting<Boolean> checkOffhand = sgGeneral.add(new BoolSetting.Builder()
        .name("offhand")
        .description("Checks if a Totem of Undying is equipped in your offhand.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> checkMainHand = sgGeneral.add(new BoolSetting.Builder()
        .name("main-hand")
        .description("Checks if a Totem of Undying is equipped in your main hand.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> alwaysShowHUD = sgGeneral.add(new BoolSetting.Builder()
        .name("always-show-hud")
        .description("Always displays the Totem HUD element regardless of totem presence.")
        .defaultValue(true)
        .build()
    );

    // Totem HUD Settings
    private final Setting<Integer> hudTotemX = sgTotemHUD.add(new IntSetting.Builder()
        .name("hud-totem-x")
        .description("Horizontal offset for Totem relative to screen crosshair.")
        .defaultValue(-45)
        .sliderRange(-500, 500)
        .build()
    );

    private final Setting<Integer> hudTotemY = sgTotemHUD.add(new IntSetting.Builder()
        .name("hud-totem-y")
        .description("Vertical offset for Totem relative to screen crosshair.")
        .defaultValue(-12)
        .sliderRange(-500, 500)
        .build()
    );

    private final Setting<Double> hudTotemSize = sgTotemHUD.add(new DoubleSetting.Builder()
        .name("hud-totem-size")
        .description("Scale size of the Totem texture.")
        .defaultValue(1.0)
        .sliderMin(0.5)
        .sliderMax(3.0)
        .decimalPlaces(1)
        .build()
    );

    // Warn Indicator Settings
    private final Setting<Integer> hudWarnX = sgWarnHUD.add(new IntSetting.Builder()
        .name("hud-warn-x")
        .description("Horizontal offset for Warn indicator relative to Totem.")
        .defaultValue(10)
        .sliderRange(-100, 100)
        .build()
    );

    private final Setting<Integer> hudWarnY = sgWarnHUD.add(new IntSetting.Builder()
        .name("hud-warn-y")
        .description("Vertical offset for Warn indicator relative to Totem.")
        .defaultValue(-6)
        .sliderRange(-100, 100)
        .build()
    );

    private final Setting<Double> hudWarnSize = sgWarnHUD.add(new DoubleSetting.Builder()
        .name("hud-warn-size")
        .description("Scale size of the Warn badge indicator.")
        .defaultValue(1.0)
        .sliderMin(0.5)
        .sliderMax(3.0)
        .decimalPlaces(1)
        .build()
    );

    public TotemWarn(Category category) {
        super(category, "totem-warn", "Warns you when a Totem of Undying is not equipped in your selected hand(s).");
    }

    private boolean isTotemEquipped() {
        if (mc.player == null) return false;

        boolean offhandValid = !checkOffhand.get() || mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
        boolean mainhandValid = !checkMainHand.get() || mc.player.getMainHandStack().isOf(Items.TOTEM_OF_UNDYING);

        return offhandValid && mainhandValid;
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.player == null || mc.options.hudHidden) return;

        boolean hasTotem = isTotemEquipped();

        if (!hasTotem || alwaysShowHUD.get()) {
            float totemScale = hudTotemSize.get().floatValue();
            float warnScale = hudWarnSize.get().floatValue();

            // Hitung posisi tengah relatif ke crosshair
            float centerX = mc.getWindow().getScaledWidth() / 2.0f;
            float centerY = mc.getWindow().getScaledHeight() / 2.0f;

            float totemRenderX = centerX + hudTotemX.get().floatValue();
            float totemRenderY = centerY + hudTotemY.get().floatValue();

            ItemStack totemStack = new ItemStack(Items.TOTEM_OF_UNDYING);

            // 1. Render Tekstur Totem (Centered)
            event.drawContext.getMatrices().pushMatrix();
            event.drawContext.getMatrices().translate(totemRenderX, totemRenderY);
            event.drawContext.getMatrices().scale(totemScale, totemScale);

            event.drawContext.drawItem(totemStack, -8, -8);

            event.drawContext.getMatrices().popMatrix();

            // 2. Render Tanda Seru "!" Indicator jika Totem tidak ada
            if (!hasTotem) {
                String warningText = "!";

                // Posisi badge peringatan independen berpatokan pada Totem
                float badgeX = totemRenderX + (hudWarnX.get().floatValue() * totemScale);
                float badgeY = totemRenderY + (hudWarnY.get().floatValue() * totemScale);
                float badgeSize = 12.0f * warnScale;

                Renderer2D.COLOR.begin();
                Renderer2D.COLOR.quad(badgeX, badgeY, badgeSize, badgeSize, new Color(220, 20, 20, 240));
                Renderer2D.COLOR.render();

                // Render karakter "!" di tengah badge sesuai skala Warn Size
                TextRenderer textRenderer = TextRenderer.get();
                float textWidth = (float) textRenderer.getWidth(warningText) * warnScale;
                float textHeight = (float) textRenderer.getHeight() * warnScale;

                float textX = badgeX + (badgeSize - textWidth) / 2.0f;
                float textY = badgeY + (badgeSize - textHeight) / 2.0f;

                textRenderer.begin(warnScale);
                textRenderer.render(warningText, textX, textY, new Color(255, 255, 255, 255), true);
                textRenderer.end();
            }
        }
    }
}
