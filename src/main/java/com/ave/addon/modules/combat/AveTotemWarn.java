package com.ave.addon.modules.combat;

import com.ave.addon.utils.TextureUtils;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveTotemWarn extends Module {

    private static final Identifier INTERNAL_AVE_TOTEM = Identifier.of("ave-addon", "textures/totem_ave.png");
    static final Identifier VANILLA_TOTEM = Identifier.of("minecraft", "textures/item/totem_of_undying.png");

    private Identifier customExternalTotem = null;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgTotemHUD = settings.createGroup("Totem HUD Configuration");
    private final SettingGroup sgWarnHUD = settings.createGroup("Warn HUD Configuration");

    // --- GENERAL SETTINGS ---
    private final Setting<Boolean> useAveTotem = sgGeneral.add(new BoolSetting.Builder()
        .name("using-totem-texture-ave")
        .description("Uses AVE custom Totem texture instead of vanilla item renderer.")
        .defaultValue(true)
        .build()
    );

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

    // --- TOTEM HUD SETTINGS ---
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

    // --- WARN INDICATOR SETTINGS ---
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

    public AveTotemWarn(Category category) {
        super(category, "ave-totem-warn", "Warns you when a Totem of Undying is not equipped in your selected hand(s).");
    }

    @Override
    public void onActivate() {
        reloadCustomTexture();
    }

    private void reloadCustomTexture() {
        File assetsDir = new File(MinecraftClient.getInstance().runDirectory, "AVE_Addon/Assets");

        if (!assetsDir.exists() && !assetsDir.mkdirs()) {
            warning("Failed to create AVE_Addon/Assets directory!");
        }

        File externalFile = new File(assetsDir, "totem_ave.png");

        // 1. Coba copy dari internal JAR
        if (!externalFile.exists()) {
            boolean copied = false;
            try {
                if (MinecraftClient.getInstance().getResourceManager().getResource(INTERNAL_AVE_TOTEM).isPresent()) {
                    try (InputStream in = MinecraftClient.getInstance().getResourceManager()
                        .getResource(INTERNAL_AVE_TOTEM).get().getInputStream();
                         FileOutputStream out = new FileOutputStream(externalFile)) {
                        byte[] buffer = new byte[1024];
                        int bytesRead;
                        while ((bytesRead = in.read(buffer)) != -1) {
                            out.write(buffer, 0, bytesRead);
                        }
                        copied = true;
                        info("Successfully extracted totem_ave.png to .minecraft/AVE_Addon/Assets/");
                    }
                }
            } catch (Exception ignored) {}

            // 2. Jika di JAR gak ketemu, buatkan dummy notification file agar user tau filenya tinggal ditaro di mana
            if (!copied) {
                warning("Default texture not found in jar! Place your 'totem_ave.png' inside .minecraft/AVE_Addon/Assets/");
            }
        }

        // 3. Load file dari .minecraft/AVE_Addon/Assets/totem_ave.png
        if (externalFile.exists()) {
            customExternalTotem = TextureUtils.loadExternalTexture("totem_ave", externalFile);
        }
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

            float centerX = mc.getWindow().getScaledWidth() / 2.0f;
            float centerY = mc.getWindow().getScaledHeight() / 2.0f;

            float totemRenderX = centerX + hudTotemX.get().floatValue();
            float totemRenderY = centerY + hudTotemY.get().floatValue();

            // 1. RENDER TOTEM TEXTURE / ITEM
            if (useAveTotem.get()) {
                Identifier activeTotem = (customExternalTotem != null) ? customExternalTotem : INTERNAL_AVE_TOTEM;
                int size = (int) (16 * totemScale);

                event.drawContext.drawTexture(
                    RenderPipelines.GUI_TEXTURED,
                    activeTotem,
                    (int) (totemRenderX - (size / 2.0f)),
                    (int) (totemRenderY - (size / 2.0f)),
                    0.0f, 0.0f,
                    size, size,
                    size, size
                );
            } else {
                ItemStack totemStack = new ItemStack(Items.TOTEM_OF_UNDYING);
                event.drawContext.getMatrices().pushMatrix();
                event.drawContext.getMatrices().translate(totemRenderX, totemRenderY);
                event.drawContext.getMatrices().scale(totemScale, totemScale);

                event.drawContext.drawItem(totemStack, -8, -8);

                event.drawContext.getMatrices().popMatrix();
            }

            // 2. RENDER WARN BADGE "!" JIKA TOTEM TIDAK TERPASANG
            if (!hasTotem) {
                String warningText = "!";

                float badgeX = totemRenderX + (hudWarnX.get().floatValue() * totemScale);
                float badgeY = totemRenderY + (hudWarnY.get().floatValue() * totemScale);
                float badgeSize = 12.0f * warnScale;

                Renderer2D.COLOR.begin();
                Renderer2D.COLOR.quad(badgeX, badgeY, badgeSize, badgeSize, new Color(220, 20, 20, 240));
                Renderer2D.COLOR.render();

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
