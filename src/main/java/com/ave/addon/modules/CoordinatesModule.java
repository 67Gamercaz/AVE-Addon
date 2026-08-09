package com.ave.addon.modules;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class CoordinatesModule extends Module {
    private static final DecimalFormat FORMAT = new DecimalFormat("0.000", DecimalFormatSymbols.getInstance(Locale.US));

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    // Slider Posisi & Ukuran Layout
    private final Setting<Integer> posX = sgGeneral.add(new IntSetting.Builder()
        .name("x-position")
        .defaultValue(20)
        .sliderMax(1920)
        .build()
    );

    private final Setting<Integer> posY = sgGeneral.add(new IntSetting.Builder()
        .name("y-position")
        .defaultValue(20)
        .sliderMax(1080)
        .build()
    );

    private final Setting<Double> scale = sgGeneral.add(new DoubleSetting.Builder()
        .name("size-scale")
        .defaultValue(1.0)
        .sliderMin(0.5)
        .sliderMax(3.0)
        .build()
    );

    // Template Teks Kustom
    private final Setting<String> templateText = sgGeneral.add(new StringSetting.Builder()
        .name("text-template")
        .description("Template for coordinates text. Use {x}, {y}, {z}")
        .defaultValue("XYZ: {x} / {y} / {z}")
        .build()
    );

    // Kosmetik Skema Warna & Background
    private final Setting<Boolean> drawBackground = sgGeneral.add(new BoolSetting.Builder()
        .name("draw-background")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> textColor = sgGeneral.add(new ColorSetting.Builder()
        .name("text-color")
        .defaultValue(new SettingColor(255, 255, 255))
        .build()
    );

    private final Setting<SettingColor> background = sgGeneral.add(new ColorSetting.Builder()
        .name("background-color")
        .defaultValue(new SettingColor(0, 0, 0, 200))
        .build()
    );

    private final Setting<SettingColor> border = sgGeneral.add(new ColorSetting.Builder()
        .name("border-color")
        .defaultValue(new SettingColor(180, 0, 255))
        .build()
    );

    public CoordinatesModule(Category category) {
        super(category, "coordinates-hud", "Displays custom coordinates HUD on screen.");
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.player == null || mc.world == null) return;

        // 1. Ambil data posisi
        String x = FORMAT.format(mc.player.getX());
        String y = FORMAT.format(mc.player.getY());
        String z = FORMAT.format(mc.player.getZ());

        String text = templateText.get()
            .replace("{x}", x)
            .replace("{y}", y)
            .replace("{z}", z);

        // 2. Ambil nilai slider & kalkulasi skala
        double s = scale.get();
        double startX = posX.get().doubleValue();
        double startY = posY.get().doubleValue();

        double hPad = 6 * s;
        double vPad = 4 * s;

        // Skala diterapkan langsung ke TextRenderer Meteor
        TextRenderer textRenderer = TextRenderer.get();

        double textW = textRenderer.getWidth(text) * s;
        double textH = textRenderer.getHeight() * s;

        double baseW = textW + hPad * 2;
        double baseH = textH + vPad * 2;

        // 3. Render Background & Outline jika diaktifkan
        if (drawBackground.get()) {
            Renderer2D.COLOR.begin();
            drawRoundedBox(startX, startY, baseW, baseH, s);
            Renderer2D.COLOR.render();

            // Render Teks berpindah posisi & ter-scale dengan pas
            textRenderer.begin(s);
            textRenderer.render(text, startX + hPad, startY + vPad, textColor.get(), false);
            textRenderer.end();
        } else {
            textRenderer.begin(s);
            textRenderer.render(text, startX, startY, textColor.get(), false);
            textRenderer.end();
        }
    }

    private void drawRoundedBox(double x, double y, double w, double h, double scale) {
        Color bg = background.get();
        Color out = border.get();

        double corner = Math.max(1, 2 * scale);
        double line = Math.max(1, 1 * scale);

        // Background
        Renderer2D.COLOR.quad(x + corner, y, w - corner * 2, h, bg);
        Renderer2D.COLOR.quad(x, y + corner, corner, h - corner * 2, bg);
        Renderer2D.COLOR.quad(x + w - corner, y + corner, corner, h - corner * 2, bg);

        // Sudut Background
        Renderer2D.COLOR.quad(x + line, y + line, line, line, bg);
        Renderer2D.COLOR.quad(x + w - corner, y + line, line, line, bg);
        Renderer2D.COLOR.quad(x + line, y + h - corner, line, line, bg);
        Renderer2D.COLOR.quad(x + w - corner, y + h - corner, line, line, bg);

        // Outline (Garis Tepi)
        Renderer2D.COLOR.quad(x + corner, y, w - corner * 2, line, out);
        Renderer2D.COLOR.quad(x + corner, y + h - line, w - corner * 2, line, out);
        Renderer2D.COLOR.quad(x, y + corner, line, h - corner * 2, out);
        Renderer2D.COLOR.quad(x + w - line, y + corner, line, h - corner * 2, out);

        // Pixel Sudut
        Renderer2D.COLOR.quad(x + line, y + line, line, line, out);
        Renderer2D.COLOR.quad(x + w - corner, y + line, line, line, out);
        Renderer2D.COLOR.quad(x + line, y + h - corner, line, line, out);
        Renderer2D.COLOR.quad(x + w - corner, y + h - corner, line, line, out);
    }
}
