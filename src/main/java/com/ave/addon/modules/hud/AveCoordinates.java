package com.ave.addon.modules.hud;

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
public class AveCoordinates extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgStyle = settings.createGroup("Cosmetics");

    // Layout Settings
    private final Setting<Integer> posX = sgGeneral.add(new IntSetting.Builder()
        .name("x-position")
        .description("Horizontal position on screen.")
        .defaultValue(20)
        .sliderMax(1920)
        .build()
    );

    private final Setting<Integer> posY = sgGeneral.add(new IntSetting.Builder()
        .name("y-position")
        .description("Vertical position on screen.")
        .defaultValue(20)
        .sliderMax(1080)
        .build()
    );

    private final Setting<Double> scale = sgGeneral.add(new DoubleSetting.Builder()
        .name("size-scale")
        .description("Scale size of the HUD text and box.")
        .defaultValue(1.0)
        .sliderMin(0.5)
        .sliderMax(3.0)
        .decimalPlaces(1)
        .build()
    );

    public enum DecimalMode {
        INTEGER("0"),
        ONE("0.0"),
        TWO("0.00"),
        THREE("0.000"),
        FOUR("0.0000"),
        FIVE("0.00000");

        private final String pattern;

        DecimalMode(String pattern) {
            this.pattern = pattern;
        }

        public String getPattern() {
            return pattern;
        }
    }

    private final Setting<DecimalMode> decimalFormatMode = sgGeneral.add(new EnumSetting.Builder<DecimalMode>()
        .name("decimal-format")
        .description("Number of decimal places for coordinates.")
        .defaultValue(DecimalMode.THREE)
        .build()
    );

    private final Setting<String> templateText = sgGeneral.add(new StringSetting.Builder()
        .name("text-template")
        .description("Template for coordinates text. Use {x}, {y}, {z}")
        .defaultValue("XYZ: {x} / {y} / {z}")
        .build()
    );

    // Style & Cosmetics Settings
    private final Setting<Boolean> hideOnF1 = sgStyle.add(new BoolSetting.Builder()
        .name("hide-on-f1")
        .description("Automatically hides the HUD when the game UI is hidden (F1 mode).")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> drawBackground = sgStyle.add(new BoolSetting.Builder()
        .name("draw-background")
        .description("Renders a stylish translucent background box behind the text.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> cornerRadius = sgStyle.add(new DoubleSetting.Builder()
        .name("corner-radius")
        .description("Roundness radius of HUD panel corners.")
        .defaultValue(5.0)
        .sliderMin(0.0)
        .sliderMax(16.0)
        .decimalPlaces(1)
        .build()
    );

    private final Setting<SettingColor> textColor = sgStyle.add(new ColorSetting.Builder()
        .name("text-color")
        .description("Color of the coordinate text.")
        .defaultValue(new SettingColor(255, 255, 255))
        .build()
    );

    private final Setting<SettingColor> background = sgStyle.add(new ColorSetting.Builder()
        .name("background-color")
        .description("Background color of the HUD box.")
        .defaultValue(new SettingColor(15, 15, 20, 210))
        .build()
    );

    private final Setting<SettingColor> border = sgStyle.add(new ColorSetting.Builder()
        .name("border-color")
        .description("Outline border color of the HUD box.")
        .defaultValue(new SettingColor(160, 32, 240, 240))
        .build()
    );

    public AveCoordinates(Category category) {
        super(category, "ave-coordinates-hud", "Displays custom coordinates HUD on screen with sleek design.");
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.player == null || mc.world == null) return;

        // Check F1 mode (if options hideOnF1 is active and HUD is hidden by game options)
        if (hideOnF1.get() && mc.options.hudHidden) {
            return;
        }

        // Format coordinates according to user selection
        DecimalFormat format = new DecimalFormat(decimalFormatMode.get().getPattern(), DecimalFormatSymbols.getInstance(Locale.US));

        String x = format.format(mc.player.getX());
        String y = format.format(mc.player.getY());
        String z = format.format(mc.player.getZ());

        String text = templateText.get()
            .replace("{x}", x)
            .replace("{y}", y)
            .replace("{z}", z);

        double s = scale.get();
        double startX = posX.get().doubleValue();
        double startY = posY.get().doubleValue();

        double hPad = 8 * s;
        double vPad = 5 * s;

        TextRenderer textRenderer = TextRenderer.get();

        double textW = textRenderer.getWidth(text) * s;
        double textH = textRenderer.getHeight() * s;

        double baseW = textW + hPad * 2;
        double baseH = textH + vPad * 2;

        if (drawBackground.get()) {
            Renderer2D.COLOR.begin();
            drawAdvancedBox(startX, startY, baseW, baseH, s);
            Renderer2D.COLOR.render();

            textRenderer.begin(s);
            textRenderer.render(text, startX + hPad, startY + vPad, textColor.get(), false);
            textRenderer.end();
        } else {
            textRenderer.begin(s);
            textRenderer.render(text, startX, startY, textColor.get(), false);
            textRenderer.end();
        }
    }

    private void drawAdvancedBox(double x, double y, double w, double h, double scale) {
        Color bg = background.get();
        Color out = border.get();

        double r = Math.min(cornerRadius.get() * scale, Math.min(w, h) / 2.0);
        double line = Math.max(1, 1.2 * scale);

        if (r <= 0) {
            Renderer2D.COLOR.quad(x, y, w, h, bg);
            Renderer2D.COLOR.quad(x, y, w, line, out);
            Renderer2D.COLOR.quad(x, y + h - line, w, line, out);
            Renderer2D.COLOR.quad(x, y + line, line, h - line * 2, out);
            Renderer2D.COLOR.quad(x + w - line, y + line, line, h - line * 2, out);
            return;
        }

        // 1. ISI BACKGROUND (FILL)
        Renderer2D.COLOR.quad(x + r, y, w - r * 2, h, bg);
        Renderer2D.COLOR.quad(x, y + r, r, h - r * 2, bg);
        Renderer2D.COLOR.quad(x + w - r, y + r, r, h - r * 2, bg);

        // Arc Fill (4 Sudut Membulat)
        drawArcFill(x + r, y + r, r, 180, 270, bg);         // Top-Left
        drawArcFill(x + w - r, y + r, r, 270, 360, bg);     // Top-Right
        drawArcFill(x + w - r, y + h - r, r, 0, 90, bg);    // Bottom-Right
        drawArcFill(x + r, y + h - r, r, 90, 180, bg);      // Bottom-Left

        // 2. BORDER OUTLINE
        Renderer2D.COLOR.quad(x + r, y, w - r * 2, line, out);                 // Top
        Renderer2D.COLOR.quad(x + r, y + h - line, w - r * 2, line, out);        // Bottom
        Renderer2D.COLOR.quad(x, y + r, line, h - r * 2, out);                 // Left
        Renderer2D.COLOR.quad(x + w - line, y + r, line, h - r * 2, out);        // Right

        // Arc Outline (4 Garis Sudut Membulat)
        drawArcOutline(x + r, y + r, r, 180, 270, line, out);       // Top-Left
        drawArcOutline(x + w - r, y + r, r, 270, 360, line, out);   // Top-Right
        drawArcOutline(x + w - r, y + h - r, r, 0, 90, line, out);  // Bottom-Right
        drawArcOutline(x + r, y + h - r, r, 90, 180, line, out);    // Bottom-Left
    }

    private void drawArcFill(double cx, double cy, double r, int startAngle, int endAngle, Color color) {
        int segments = 8;
        for (int i = 0; i < segments; i++) {
            double a1 = Math.toRadians(startAngle + (endAngle - startAngle) * (i / (double) segments));
            double a2 = Math.toRadians(startAngle + (endAngle - startAngle) * ((i + 1) / (double) segments));

            double x1 = cx + Math.cos(a1) * r;
            double y1 = cy + Math.sin(a1) * r;
            double x2 = cx + Math.cos(a2) * r;
            double y2 = cy + Math.sin(a2) * r;

            Renderer2D.COLOR.triangle(cx, cy, x1, y1, x2, y2, color);
        }
    }

    private void drawArcOutline(double cx, double cy, double r, int startAngle, int endAngle, double thickness, Color color) {
        int segments = 8;
        for (int i = 0; i < segments; i++) {
            double a1 = Math.toRadians(startAngle + (endAngle - startAngle) * (i / (double) segments));
            double a2 = Math.toRadians(startAngle + (endAngle - startAngle) * ((i + 1) / (double) segments));

            double x1 = cx + Math.cos(a1) * (r - thickness);
            double y1 = cy + Math.sin(a1) * (r - thickness);
            double x2 = cx + Math.cos(a1) * r;
            double y2 = cy + Math.sin(a1) * r;

            double x3 = cx + Math.cos(a2) * r;
            double y3 = cy + Math.sin(a2) * r;
            double x4 = cx + Math.cos(a2) * (r - thickness);
            double y4 = cy + Math.sin(a2) * (r - thickness);

            // Ganti quad 4-titik dengan 2 buah triangle bawaan Meteor Client
            Renderer2D.COLOR.triangle(x1, y1, x2, y2, x3, y3, color);
            Renderer2D.COLOR.triangle(x1, y1, x3, y3, x4, y4, color);
        }
    }
}
