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
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.SkinTextures;

import java.util.*;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class PlayerOnlineList extends Module {
    // =====================================================
    // Settings
    // =====================================================

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgVisual = settings.createGroup("Visual");

    private final Setting<Double> xPos = sgGeneral.add(new DoubleSetting.Builder()
        .name("x")
        .description("HUD X position.")
        .defaultValue(20)
        .sliderRange(0, 1920)
        .build()
    );

    private final Setting<Double> yPos = sgGeneral.add(new DoubleSetting.Builder()
        .name("y")
        .description("HUD Y position.")
        .defaultValue(100)
        .sliderRange(0, 1080)
        .build()
    );

    private final Setting<Double> scale = sgGeneral.add(new DoubleSetting.Builder()
        .name("scale")
        .description("HUD Scale.")
        .defaultValue(1.0)
        .sliderRange(0.5, 2.0)
        .build()
    );

    private final Setting<Double> scrollSpeed = sgGeneral.add(new DoubleSetting.Builder()
        .name("scroll-speed")
        .description("Auto scroll speed.")
        .defaultValue(45.0)
        .sliderRange(5.0, 120.0)
        .build()
    );

    private final Setting<List<String>> targetPlayers = sgGeneral.add(
        new StringListSetting.Builder()
            .name("target-players")
            .description("Players to monitor. Format: nama atau nama:label (contoh: gamercaz:owner).")
            .defaultValue(List.of(
                "gamercaz:owner",
                "idk1290"
            ))
            .build()
    );

    private final Setting<Integer> headSizeSetting = sgVisual.add(
        new IntSetting.Builder()
            .name("head-size")
            .description("Size of the player head avatar.")
            .defaultValue(12)
            .range(8, 20)
            .sliderRange(8, 20)
            .build()
    );

    private final Setting<Boolean> compactMode = sgVisual.add(
        new BoolSetting.Builder()
            .name("compact-mode")
            .description("Reduces spacing between entries to fit more players.")
            .defaultValue(false)
            .build()
    );

    private final Setting<Boolean> autoWidth = sgVisual.add(
        new BoolSetting.Builder()
            .name("auto-width")
            .description("Automatically widens the HUD to fit the longest player name.")
            .defaultValue(false)
            .build()
    );

    private final Setting<Boolean> slideAnimation = sgVisual.add(
        new BoolSetting.Builder()
            .name("slide-animation")
            .description("Adds a slide effect on top of the fade when players join/leave.")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> autoCompact = sgVisual.add(
        new BoolSetting.Builder()
            .name("auto-compact")
            .description("Offline players shrink to zero height so online players below slide up smoothly instead of leaving a gap.")
            .defaultValue(true)
            .build()
    );

    // =====================================================
    // Colors
    // =====================================================

    private final Setting<SettingColor> bgColor = sgVisual.add(
        new ColorSetting.Builder()
            .name("background")
            .defaultValue(new SettingColor(18, 18, 18, 190))
            .build()
    );

    private final Setting<SettingColor> outlineColor = sgVisual.add(
        new ColorSetting.Builder()
            .name("outline")
            .defaultValue(new SettingColor(148, 0, 211, 255))
            .build()
    );

    private final Setting<SettingColor> textColor = sgVisual.add(
        new ColorSetting.Builder()
            .name("text")
            .defaultValue(new SettingColor(255, 255, 255, 255))
            .build()
    );

    // =====================================================
    // Animation State
    // =====================================================

    private final Map<String, Float> fadeMap = new HashMap<>();

    private float scrollOffset = 0F;
    private boolean scrollingDown = true;

    // =====================================================
    // Constants
    // =====================================================

    private static final float WIDTH = 220F;
    private static final float HEADER_HEIGHT = 30F;
    private static final float MAX_LIST_HEIGHT = 120F;
    private static final float ENTRY_HEIGHT = 20F;
    private static final float PADDING = 10F;

    // =====================================================
    // Constructor
    // =====================================================

    public PlayerOnlineList(Category category) {
        super(
            category,
            "player-online-list",
            "Displays selected players currently online."
        );
    }

    @Override
    public void onActivate() {
        fadeMap.clear();
        scrollOffset = 0;
        scrollingDown = true;
    }

    // =====================================================
    // Helper
    // =====================================================

    // Format entry: "nama" atau "nama:label" (misal "gamercaz:owner")
    private String parseName(String raw) {
        int idx = raw.indexOf(':');
        return idx >= 0 ? raw.substring(0, idx) : raw;
    }

    private String parseLabel(String raw) {
        int idx = raw.indexOf(':');
        if (idx < 0) return null;
        String label = raw.substring(idx + 1).trim();
        return label.isEmpty() ? null : label;
    }

    private List<String> getOnlineTargets() {
        List<String> online = new ArrayList<>();

        if (mc.getNetworkHandler() == null)
            return online;

        Set<String> targets = new HashSet<>();

        for (String raw : targetPlayers.get()) {
            targets.add(parseName(raw).toLowerCase(Locale.ROOT));
        }

        for (PlayerListEntry entry : mc.getNetworkHandler().getPlayerList()) {
            String playerName = entry.getProfile().name();

            if (targets.contains(playerName.toLowerCase(Locale.ROOT))) {
                online.add(playerName);
            }
        }

        return online;
    }

    private PlayerListEntry findEntry(String name) {
        if (mc.getNetworkHandler() == null) return null;

        for (PlayerListEntry e : mc.getNetworkHandler().getPlayerList()) {
            if (e.getProfile().name().equalsIgnoreCase(name)) {
                return e;
            }
        }

        return null;
    }

    private void updateFade(List<String> online, float delta) {
        Set<String> onlineLower = new HashSet<>();
        for (String name : online) {
            onlineLower.add(name.toLowerCase(Locale.ROOT));
        }

        for (String raw : targetPlayers.get()) {
            float alpha = fadeMap.getOrDefault(raw, 0F);

            if (onlineLower.contains(parseName(raw).toLowerCase(Locale.ROOT))) {
                alpha += 5F * delta;
            } else {
                alpha -= 5F * delta;
            }

            if (alpha < 0F) alpha = 0F;
            if (alpha > 1F) alpha = 1F;

            fadeMap.put(raw, alpha);
        }

        // Buang entry fade untuk player yang sudah dihapus dari list target
        fadeMap.keySet().retainAll(targetPlayers.get());
    }

    // Gambar kepala player (face + hat layer) dari skin custom-nya.
    private void drawPlayerHead(DrawContext context, PlayerListEntry entry, float x, float y, float size) {
        if (entry == null) return;

        SkinTextures skinTextures = entry.getSkinTextures();
        if (skinTextures == null) return;

        PlayerSkinDrawer.draw(context, skinTextures, (int) x, (int) y, (int) size);

        // Vanilla DrawContext nge-queue draw texture (deferred), gak langsung
        // digambar. Paksa flush di sini biar kepalanya beneran kegambar.
        context.drawDeferredElements();
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.player == null || mc.getNetworkHandler() == null) return;

        float delta = (float) event.frameTime;

        List<String> online = getOnlineTargets();

        updateFade(online, delta);

        float x = xPos.get().floatValue();
        float y = yPos.get().floatValue();

        float s = scale.get().floatValue();

        float entryHeight = (compactMode.get() ? ENTRY_HEIGHT * 0.7F : ENTRY_HEIGHT) * s;

        float width;
        if (autoWidth.get()) {
            float longestWidth = 0F;
            for (String raw : targetPlayers.get()) {
                String label = parseLabel(raw);
                String display = label != null ? (parseName(raw) + " (" + label + ")") : parseName(raw);
                float w = (float) TextRenderer.get().getWidth(display);
                if (w > longestWidth) longestWidth = w;
            }

            // padding-kiri + head + gap + nama(+label) + padding-kanan
            float needed = (PADDING + headSizeSetting.get() + 4 + longestWidth + PADDING) * s;
            width = Math.max(WIDTH * s, needed);
        } else {
            width = WIDTH * s;
        }

        float header = HEADER_HEIGHT * s;
        float padding = PADDING * s;
        float maxHeight = MAX_LIST_HEIGHT * s;

        // Kalau auto-compact aktif, tinggi tiap entry ngikutin alpha fade-nya
        // (offline = 0 tinggi, online = tinggi penuh). Kalau enggak, semua
        // slot selalu makan tempat penuh walau lagi fade-out.
        float totalListHeight = 0F;
        for (String raw : targetPlayers.get()) {
            float a = fadeMap.getOrDefault(raw, 0F);
            totalListHeight += autoCompact.get() ? entryHeight * a : entryHeight;
        }

        float contentHeight = Math.min(totalListHeight, maxHeight);

        if (contentHeight < 40 * s)
            contentHeight = 40 * s;

        float totalHeight =
            header +
                contentHeight +
                padding;

        // ==========================
        // Auto Scroll
        // ==========================

        float maxScroll =
            Math.max(
                0,
                totalListHeight - maxHeight
            );

        if (maxScroll > 0) {
            float speed = scrollSpeed.get().floatValue();

            if (scrollingDown) {
                scrollOffset += speed * delta;

                if (scrollOffset >= maxScroll) {
                    scrollOffset = maxScroll;
                    scrollingDown = false;
                }
            } else {
                scrollOffset -= speed * delta;

                if (scrollOffset <= 0) {
                    scrollOffset = 0;
                    scrollingDown = true;
                }
            }
        } else {
            scrollOffset = 0;
        }

        // ==========================
        // Shadow
        // ==========================

        Renderer2D.COLOR.begin();
        Renderer2D.COLOR.quad(
            x + 3,
            y + 3,
            width,
            totalHeight,
            new Color(0, 0, 0, 35)
        );
        Renderer2D.COLOR.render();

        // ==========================
        // Background
        // ==========================

        Renderer2D.COLOR.begin();
        Renderer2D.COLOR.quad(
            x,
            y,
            width,
            totalHeight,
            bgColor.get()
        );
        Renderer2D.COLOR.render();

        // ==========================
        // Outline
        // ==========================

        Renderer2D.COLOR.begin();
        Color outline = outlineColor.get();
        Renderer2D.COLOR.boxLines(
            x,
            y,
            width,
            totalHeight,
            outline
        );
        Renderer2D.COLOR.render();

        // Inner highlight tipis (kesan lebih premium)
        Renderer2D.COLOR.begin();
        Renderer2D.COLOR.boxLines(
            x + 1,
            y + 1,
            width - 2,
            totalHeight - 2,
            new Color(outline.r, outline.g, outline.b, 45)
        );
        Renderer2D.COLOR.render();

        // ==========================
        // Separator
        // ==========================

        Renderer2D.COLOR.begin();
        Renderer2D.COLOR.quad(
            x + padding,
            y + header,
            width - padding * 2,
            1,
            new Color(130, 130, 130, 90)
        );
        Renderer2D.COLOR.render();

        // ==========================
        // Header
        // ==========================

        Color headerLabelColor = textColor.get();
        Color headerCountColor = new Color(120, 255, 150, 255);

        String headerPrefix = "Player Online: ";
        String headerCount = online.size() + "/" + targetPlayers.get().size();

        TextRenderer.get().render(
            headerPrefix,
            x + padding,
            y + 9 * s,
            headerLabelColor,
            true
        );

        double prefixWidth = TextRenderer.get().getWidth(headerPrefix);

        TextRenderer.get().render(
            headerCount,
            x + padding + (float) prefixWidth * s,
            y + 9 * s,
            headerCountColor,
            true
        );

        // ==========================
        // Player List Rendering & Fade
        // ==========================

        float listStartY = y + header + padding;
        float listHeight = maxHeight;

        event.drawContext.enableScissor(
            (int) (x * mc.getWindow().getScaleFactor()),
            (int) ((mc.getWindow().getScaledHeight() - (listStartY + listHeight)) * mc.getWindow().getScaleFactor()),
            (int) (width * mc.getWindow().getScaleFactor()),
            (int) (listHeight * mc.getWindow().getScaleFactor())
        );

        float currentY = listStartY - scrollOffset;

        boolean anyVisible = false;

        float headSize = headSizeSetting.get() * s;

        for (String raw : targetPlayers.get()) {
            float alpha = fadeMap.getOrDefault(raw, 0F);

            if (alpha > 0.001F) {
                anyVisible = true;

                if (currentY >= listStartY - entryHeight && currentY <= listStartY + listHeight) {
                    String name = parseName(raw);
                    String label = parseLabel(raw);

                    Color tColor = textColor.get();
                    Color renderTextColor = new Color(tColor.r, tColor.g, tColor.b, (int) (tColor.a * alpha));
                    Color labelColor = new Color(255, 200, 60, (int) (255 * alpha));
                    Color bulletColor = new Color(70, 255, 110, (int) (255 * alpha));

                    // Slide: masuk dari kiri saat fade-in, geser balik ke kiri saat fade-out
                    float slideOffset = slideAnimation.get() ? (1F - alpha) * -15F * s : 0F;
                    float entryX = x + slideOffset;

                    PlayerListEntry entry = findEntry(name);

                    float textStartX;
                    if (entry != null && entry.getSkinTextures() != null) {
                        // Ada skin -> gambar kepala player di kiri nama
                        drawPlayerHead(event.drawContext, entry, entryX + padding, currentY - 1, headSize);
                        textStartX = entryX + padding + headSize + 4 * s;
                    } else {
                        // Fallback: bullet biasa kalau skin belum ke-load
                        TextRenderer.get().render("●", entryX + padding, currentY, bulletColor, true);
                        textStartX = entryX + padding + 14 * s;
                    }

                    TextRenderer.get().render(name, textStartX, currentY, renderTextColor, true);

                    if (label != null) {
                        float nameWidth = (float) TextRenderer.get().getWidth(name);
                        TextRenderer.get().render(" (" + label + ")", textStartX + nameWidth * s, currentY, labelColor, true);
                    }
                }
            }

            currentY += autoCompact.get() ? entryHeight * alpha : entryHeight;
        }

        if (!anyVisible && online.isEmpty()) {
            String line1 = "No Targets Online";
            String line2 = "Waiting...";

            double w1 = TextRenderer.get().getWidth(line1);
            double w2 = TextRenderer.get().getWidth(line2);

            float cx1 = x + (width / 2.0F) - ((float) w1 / 2.0F);
            float cx2 = x + (width / 2.0F) - ((float) w2 / 2.0F);

            Color grayColor = new Color(180, 180, 180, 255);
            TextRenderer.get().render(line1, cx1, listStartY + 15 * s, grayColor, true);
            TextRenderer.get().render(line2, cx2, listStartY + 32 * s, grayColor, true);
        }

        event.drawContext.disableScissor();
    }
}
