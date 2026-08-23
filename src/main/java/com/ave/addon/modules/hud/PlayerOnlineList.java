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
        .defaultValue(35.0)
        .sliderRange(5.0, 120.0)
        .build()
    );

    private final Setting<List<String>> targetPlayers = sgGeneral.add(
        new StringListSetting.Builder()
            .name("target-players")
            .description("Players to monitor. Format: name or name:label (e.g. gamercaz:owner).")
            .defaultValue(List.of(
                "gamercaz:owner",
                "idk1290:admin"
            ))
            .build()
    );

    private final Setting<Integer> headSizeSetting = sgVisual.add(
        new IntSetting.Builder()
            .name("head-size")
            .description("Size of the player head avatar.")
            .defaultValue(14)
            .range(8, 24)
            .sliderRange(8, 24)
            .build()
    );

    private final Setting<Double> cornerRadius = sgVisual.add(
        new DoubleSetting.Builder()
            .name("corner-radius")
            .description("Roundness radius of HUD panel corners.")
            .defaultValue(6.0)
            .sliderMin(0.0)
            .sliderMax(16.0)
            .decimalPlaces(1)
            .build()
    );

    private final Setting<Boolean> hideOnF1 = sgVisual.add(
        new BoolSetting.Builder()
            .name("hide-on-f1")
            .description("Automatically hides the HUD when the game UI is hidden (F1 mode).")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> showPing = sgVisual.add(
        new BoolSetting.Builder()
            .name("show-ping")
            .description("Displays latency/ping status for online players.")
            .defaultValue(true)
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
            .description("Automatically widens the HUD to fit the longest player name and badge.")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> slideAnimation = sgVisual.add(
        new BoolSetting.Builder()
            .name("slide-animation")
            .description("Adds a smooth slide effect on fade in/out.")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> autoCompact = sgVisual.add(
        new BoolSetting.Builder()
            .name("auto-compact")
            .description("Offline players collapse smoothly so online players slide up.")
            .defaultValue(true)
            .build()
    );

    // =====================================================
    // Colors
    // =====================================================

    private final Setting<SettingColor> bgColor = sgVisual.add(
        new ColorSetting.Builder()
            .name("background")
            .defaultValue(new SettingColor(15, 15, 20, 205))
            .build()
    );

    private final Setting<SettingColor> headerBgColor = sgVisual.add(
        new ColorSetting.Builder()
            .name("header-background")
            .defaultValue(new SettingColor(25, 25, 35, 230))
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

    private final Setting<SettingColor> badgeColor = sgVisual.add(
        new ColorSetting.Builder()
            .name("badge-color")
            .defaultValue(new SettingColor(255, 170, 0, 255))
            .build()
    );

    // =====================================================
    // Animation & State
    // =====================================================

    private final Map<String, Float> fadeMap = new HashMap<>();
    private float scrollOffset = 0F;
    private boolean scrollingDown = true;

    private static final float BASE_WIDTH = 230F;
    private static final float HEADER_HEIGHT = 28F;
    private static final float MAX_LIST_HEIGHT = 130F;
    private static final float ENTRY_HEIGHT = 22F;
    private static final float PADDING = 8F;

    public PlayerOnlineList(Category category) {
        super(category, "player-online-list", "Displays selected players currently online with modern UI.");
    }

    @Override
    public void onActivate() {
        fadeMap.clear();
        scrollOffset = 0;
        scrollingDown = true;
    }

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
        if (mc.getNetworkHandler() == null) return online;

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
                alpha += 6F * delta;
            } else {
                alpha -= 6F * delta;
            }
            fadeMap.put(raw, Math.max(0F, Math.min(1F, alpha)));
        }
        fadeMap.keySet().retainAll(targetPlayers.get());
    }

    private void drawPlayerHead(DrawContext context, PlayerListEntry entry, float x, float y, float size) {
        if (entry == null) return;
        SkinTextures skinTextures = entry.getSkinTextures();
        if (skinTextures == null) return;

        PlayerSkinDrawer.draw(context, skinTextures, (int) x, (int) y, (int) size);
        context.drawDeferredElements();
    }

    private void drawRoundedQuad(float x, float y, float w, float h, float r, Color color) {
        if (r <= 0) {
            Renderer2D.COLOR.quad(x, y, w, h, color);
            return;
        }

        // Badan utama
        Renderer2D.COLOR.quad(x + r, y, w - (r * 2), h, color);
        // Sayap kiri & kanan
        Renderer2D.COLOR.quad(x, y + r, r, h - (r * 2), color);
        Renderer2D.COLOR.quad(x + w - r, y + r, r, h - (r * 2), color);
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.player == null || mc.getNetworkHandler() == null) return;

        // Check F1 mode hide condition
        if (hideOnF1.get() && mc.options.hudHidden) {
            return;
        }

        float delta = (float) event.frameTime;
        List<String> online = getOnlineTargets();
        updateFade(online, delta);

        float x = xPos.get().floatValue();
        float y = yPos.get().floatValue();
        float s = scale.get().floatValue();
        float r = cornerRadius.get().floatValue() * s;

        float entryHeight = (compactMode.get() ? ENTRY_HEIGHT * 0.75F : ENTRY_HEIGHT) * s;
        float headSize = headSizeSetting.get() * s;

        // Auto width calculation
        float width;
        if (autoWidth.get()) {
            float maxRowWidth = 0F;
            for (String raw : targetPlayers.get()) {
                String name = parseName(raw);
                String label = parseLabel(raw);
                float nameW = (float) TextRenderer.get().getWidth(name);
                float labelW = label != null ? (float) TextRenderer.get().getWidth(label) + 8F : 0F;
                float pingW = showPing.get() ? 25F : 0F;

                float rowWidth = headSize + 6F + nameW + (labelW > 0 ? labelW + 4F : 0F) + pingW;
                if (rowWidth > maxRowWidth) maxRowWidth = rowWidth;
            }
            float needed = (PADDING * 2F + maxRowWidth) * s;
            width = Math.max(BASE_WIDTH * s, needed);
        } else {
            width = BASE_WIDTH * s;
        }

        float header = HEADER_HEIGHT * s;
        float padding = PADDING * s;
        float maxHeight = MAX_LIST_HEIGHT * s;

        float totalListHeight = 0F;
        for (String raw : targetPlayers.get()) {
            float a = fadeMap.getOrDefault(raw, 0F);
            totalListHeight += autoCompact.get() ? entryHeight * a : entryHeight;
        }

        float contentHeight = Math.max(35F * s, Math.min(totalListHeight, maxHeight));
        float totalHeight = header + contentHeight + padding;

        // Auto Scroll Engine
        float maxScroll = Math.max(0F, totalListHeight - maxHeight);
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
            scrollOffset = 0F;
        }

        // ==========================================
        // RENDER GUI BACKDROP WITH ROUNDED CORNERS
        // ==========================================

        Renderer2D.COLOR.begin();

        // 1. Drop Shadow (Rounded)
        drawRoundedQuad(x + 3F, y + 3F, width, totalHeight, r, new Color(0, 0, 0, 50));

        // 2. Main Background Panel (Rounded)
        drawRoundedQuad(x, y, width, totalHeight, r, bgColor.get());

        // 3. Header Card Accent Background (Top Rounded)
        if (r > 0) {
            Renderer2D.COLOR.quad(x + r, y, width - (r * 2), header, headerBgColor.get());
            Renderer2D.COLOR.quad(x, y + r, r, header - r, headerBgColor.get());
            Renderer2D.COLOR.quad(x + width - r, y + r, r, header - r, headerBgColor.get());
        } else {
            Renderer2D.COLOR.quad(x, y, width, header, headerBgColor.get());
        }

        // 4. Accent Separator Glow Line
        Color outline = outlineColor.get();
        Renderer2D.COLOR.quad(x + padding, y + header - 1F, width - padding * 2F, 1.5F, outline);

        Renderer2D.COLOR.render();

        // ==========================================
        // HEADER TITLE & COUNTER
        // ==========================================

        String headerPrefix = "Targets Online";
        String headerCount = online.size() + "/" + targetPlayers.get().size();

        TextRenderer.get().render(headerPrefix, x + padding, y + 8F * s, textColor.get(), true);

        double countWidth = TextRenderer.get().getWidth(headerCount);
        TextRenderer.get().render(
            headerCount,
            x + width - padding - (float) countWidth * s,
            y + 8F * s,
            new Color(100, 255, 160, 255),
            true
        );

        // ==========================================
        // PLAYER SCISSOR LIST VIEWPORT
        // ==========================================

        float listStartY = y + header + (padding / 2F);
        float listHeight = maxHeight;

        double guiScaleFactor = mc.getWindow().getScaleFactor();
        int scissorX = (int) Math.round(x * guiScaleFactor);
        int scissorY = (int) Math.round((mc.getWindow().getScaledHeight() - (listStartY + listHeight)) * guiScaleFactor);
        int scissorW = (int) Math.round(width * guiScaleFactor);
        int scissorH = (int) Math.round(listHeight * guiScaleFactor);

        event.drawContext.enableScissor(
            Math.max(0, scissorX),
            Math.max(0, scissorY),
            Math.max(1, scissorW),
            Math.max(1, scissorH)
        );

        float currentY = listStartY - scrollOffset;
        boolean anyVisible = false;

        for (String raw : targetPlayers.get()) {
            float alpha = fadeMap.getOrDefault(raw, 0F);

            if (alpha > 0.001F) {
                anyVisible = true;

                if (currentY >= listStartY - entryHeight && currentY <= listStartY + listHeight) {
                    String name = parseName(raw);
                    String label = parseLabel(raw);

                    Color baseTextColor = textColor.get();
                    Color renderTextColor = new Color(baseTextColor.r, baseTextColor.g, baseTextColor.b, (int) (baseTextColor.a * alpha));
                    Color bulletColor = new Color(70, 255, 110, (int) (255 * alpha));

                    float slideOffset = slideAnimation.get() ? (1F - alpha) * -18F * s : 0F;
                    float entryX = x + slideOffset;

                    PlayerListEntry entry = findEntry(name);

                    // 1. Draw Skin Head / Bullet Avatar
                    float textStartX;
                    if (entry != null && entry.getSkinTextures() != null) {
                        drawPlayerHead(event.drawContext, entry, entryX + padding, currentY + 1F, headSize);
                        textStartX = entryX + padding + headSize + 6F * s;
                    } else {
                        TextRenderer.get().render("●", entryX + padding, currentY + 2F * s, bulletColor, true);
                        textStartX = entryX + padding + 12F * s;
                    }

                    // 2. Draw Player Name
                    TextRenderer.get().render(name, textStartX, currentY + 2F * s, renderTextColor, true);
                    float nameWidth = (float) TextRenderer.get().getWidth(name) * s;

                    // 3. Draw Badge Tag (Rounded Badge)
                    if (label != null) {
                        float badgeX = textStartX + nameWidth + 5F * s;
                        float badgeWidth = (float) TextRenderer.get().getWidth(label) * s + 6F * s;
                        float badgeHeight = 10F * s;
                        float badgeR = 2.5F * s;

                        Color bgBadge = badgeColor.get();
                        Color renderBadgeBg = new Color(bgBadge.r, bgBadge.g, bgBadge.b, (int) (80 * alpha));
                        Color renderBadgeText = new Color(255, 220, 120, (int) (255 * alpha));

                        Renderer2D.COLOR.begin();
                        drawRoundedQuad(badgeX, currentY + 2F * s, badgeWidth, badgeHeight, badgeR, renderBadgeBg);
                        Renderer2D.COLOR.render();

                        TextRenderer.get().render(label, badgeX + 3F * s, currentY + 2F * s, renderBadgeText, true);
                    }

                    // 4. Draw Ping Latency Indicator
                    if (showPing.get() && entry != null) {
                        int ping = entry.getLatency();
                        String pingStr = ping + "ms";
                        Color pingColor = ping < 100 ? new Color(100, 255, 100, (int) (200 * alpha)) :
                            ping < 200 ? new Color(255, 200, 80, (int) (200 * alpha)) :
                            new Color(255, 80, 80, (int) (200 * alpha));

                        float pingW = (float) TextRenderer.get().getWidth(pingStr) * s;
                        TextRenderer.get().render(pingStr, x + width - padding - pingW, currentY + 2F * s, pingColor, true);
                    }
                }
            }

            currentY += autoCompact.get() ? entryHeight * alpha : entryHeight;
        }

        // Empty Status Placeholder
        if (!anyVisible && online.isEmpty()) {
            String line1 = "No Targets Online";
            String line2 = "Waiting...";

            float w1 = (float) TextRenderer.get().getWidth(line1) * s;
            float w2 = (float) TextRenderer.get().getWidth(line2) * s;

            float cx1 = x + (width / 2.0F) - (w1 / 2.0F);
            float cx2 = x + (width / 2.0F) - (w2 / 2.0F);

            Color grayColor = new Color(160, 160, 170, 180);
            TextRenderer.get().render(line1, cx1, listStartY + 12F * s, grayColor, true);
            TextRenderer.get().render(line2, cx2, listStartY + 26F * s, grayColor, true);
        }

        event.drawContext.disableScissor();
    }
}
