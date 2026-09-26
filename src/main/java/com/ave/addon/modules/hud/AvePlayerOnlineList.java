package com.ave.addon.modules.hud;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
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
import net.minecraft.client.toast.SystemToast;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;


import java.util.*;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AvePlayerOnlineList extends Module {

    // =====================================================
    // Settings
    // =====================================================

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgVisual = settings.createGroup("Visual");
    private final SettingGroup sgMsg = settings.createGroup("Msg");

    private final Queue<Map.Entry<String, String>> toastQueue = new LinkedList<>();
    private int toastTickTimer = 0;
    private static final int TOAST_DELAY_TICKS = 15; // Jeda antar Toast (misal: 15 tick ≈ 0.75 detik)

    private enum MsgMode {
        Toast,
        Chat,
        Both
    }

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

    private final Setting<MsgMode> msgMode = sgMsg.add(
        new EnumSetting.Builder<MsgMode>()
            .name("mode")
            .description("How player join/leave notifications are displayed.")
            .defaultValue(MsgMode.Toast)
            .build()
    );

    private final Setting<Integer> toastNotificationLimit = sgMsg.add(
        new IntSetting.Builder()
            .name("limit-toast-notification")
            .description("Maximum number of toast notifications processed in one update.")
            .defaultValue(1)
            .min(1)
            .max(5)
            .sliderRange(1, 5)
            .visible(() -> msgMode.get() == MsgMode.Toast || msgMode.get() == MsgMode.Both)
            .build()
    );

    private final Setting<Integer> chatNotificationLimit = sgMsg.add(
        new IntSetting.Builder()
            .name("limit-chat-notification")
            .description("Maximum number of chat notifications processed in one update.")
            .defaultValue(1)
            .min(1)
            .max(100)
            .sliderRange(1, 100)
            .visible(() -> msgMode.get() == MsgMode.Chat || msgMode.get() == MsgMode.Both)
            .build()
    );

    private final Setting<Boolean> msgSound = sgMsg.add(
        new BoolSetting.Builder()
            .name("msg-sound")
            .description("Plays the experience orb pickup sound when a player joins or leaves.")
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
    private final Set<String> previousOnline = new HashSet<>();
    private float scrollOffset = 0F;
    private boolean scrollingDown = true;

    private static final float BASE_WIDTH = 230F;
    private static final float HEADER_HEIGHT = 28F;
    private static final float MAX_LIST_HEIGHT = 130F;
    private static final float ENTRY_HEIGHT = 22F;
    private static final float PADDING = 8F;
    private static final float EMPTY_STATE_HEIGHT = 42F;

    private static final float HEAD_RENDER_SCALE = 2.0F;

    public AvePlayerOnlineList(Category category) {
        super(category, "ave-player-online-list", "Displays selected players currently online with modern UI.");
    }

    @Override
    public void onActivate() {
        fadeMap.clear();
        previousOnline.clear();
        previousOnline.addAll(getOnlineTargetSet());
        scrollOffset = 0;
        scrollingDown = true;
    }

    @Override
    public void onDeactivate() {
        previousOnline.clear();
        fadeMap.clear();
        toastQueue.clear();
        toastTickTimer = 0;
        scrollOffset = 0F;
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

    private Set<String> getOnlineTargetSet() {
        Set<String> online = new HashSet<>();
        for (String name : getOnlineTargets()) {
            online.add(name.toLowerCase(Locale.ROOT));
        }
        return online;
    }

    private String getTargetDisplayName(String lowerName) {
        for (String raw : targetPlayers.get()) {
            String name = parseName(raw);
            if (name.equalsIgnoreCase(lowerName)) return name;
        }
        return lowerName;
    }

    private void notifyPlayerChange(String name, boolean joined, boolean showToast, boolean showChat) {
        String title = joined ? "Target Joined" : "Target Left";
        String message = joined
            ? name + " is now online."
            : name + " went offline.";

        if (showToast) {
            SystemToast.show(
                mc.getToastManager(),
                SystemToast.Type.PERIODIC_NOTIFICATION,
                Text.literal(title),
                Text.literal(message)
            );
        }

        if (showChat) {
            Formatting accentColor = joined ? Formatting.GREEN : Formatting.RED;
            Formatting badgeBg = joined ? Formatting.DARK_GREEN : Formatting.DARK_RED;
            String eventTag = joined ? "JOIN" : "QUIT";
            String actionText = joined ? "has joined" : "has left";

            Text chatMessage = Text.literal(" ")
                // Client Prefix: [AVE]
                .append(Text.literal("[").formatted(Formatting.DARK_GRAY))
                .append(Text.literal("AVE").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD))
                .append(Text.literal("] ").formatted(Formatting.DARK_GRAY))
                // Event Badge: [JOIN] / [QUIT]
                .append(Text.literal("[").formatted(Formatting.DARK_GRAY))
                .append(Text.literal(eventTag).formatted(accentColor, Formatting.BOLD))
                .append(Text.literal("] ").formatted(Formatting.DARK_GRAY))
                // Separator Arrow
                .append(Text.literal("» ").formatted(Formatting.DARK_GRAY))
                // Player Name
                .append(Text.literal(name).formatted(Formatting.WHITE, Formatting.BOLD))
                // Action Status
                .append(Text.literal(" " + actionText + " the server.").formatted(Formatting.GRAY));

            mc.player.sendMessage(chatMessage, false);
        }

        if (msgSound.get()) {
            mc.player.playSound(
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                1.0F,
                joined ? 1.2F : 0.8F
            );
        }
    }

    private void updateNotifications(List<String> online) {
        Set<String> currentOnline = new HashSet<>();
        Map<String, String> displayNames = new HashMap<>();

        for (String name : online) {
            String lower = name.toLowerCase(Locale.ROOT);
            currentOnline.add(lower);
            displayNames.put(lower, name);
        }

        if (previousOnline.isEmpty() && currentOnline.isEmpty()) return;

        List<String> joined = new ArrayList<>();
        List<String> left = new ArrayList<>();

        for (String name : currentOnline) {
            if (!previousOnline.contains(name)) {
                joined.add(displayNames.getOrDefault(name, name));
            }
        }

        for (String name : previousOnline) {
            if (!currentOnline.contains(name)) {
                left.add(getTargetDisplayName(name));
            }
        }

        boolean useToast = msgMode.get() == MsgMode.Toast || msgMode.get() == MsgMode.Both;
        boolean useChat = msgMode.get() == MsgMode.Chat || msgMode.get() == MsgMode.Both;

        int limitToast = toastNotificationLimit.get();
        int limitChat = chatNotificationLimit.get();

        // 1. Process Joined Players
        if (!joined.isEmpty()) {
            if (useToast) {
                int count = Math.min(joined.size(), limitToast);
                for (int i = 0; i < count; i++) {
                    toastQueue.add(Map.entry("Target Joined", joined.get(i) + " is now online."));
                }
            }
            if (useChat) {
                int count = Math.min(joined.size(), limitChat);
                for (int i = 0; i < count; i++) {
                    sendChatMessage(joined.get(i), true);
                }
            }
        }

        // 2. Process Left Players
        if (!left.isEmpty()) {
            if (useToast) {
                int count = Math.min(left.size(), limitToast);
                for (int i = 0; i < count; i++) {
                    toastQueue.add(Map.entry("Target Left", left.get(i) + " went offline."));
                }
            }
            if (useChat) {
                int count = Math.min(left.size(), limitChat);
                for (int i = 0; i < count; i++) {
                    sendChatMessage(left.get(i), false);
                }
            }
        }

        if ((!joined.isEmpty() || !left.isEmpty()) && msgSound.get()) {
            mc.player.playSound(
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                1.0F,
                !joined.isEmpty() ? 1.2F : 0.8F
            );
        }

        previousOnline.clear();
        previousOnline.addAll(currentOnline);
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

    private void drawPlayerHead(
        DrawContext context,
        PlayerListEntry entry,
        float x,
        float y,
        float size
    ) {
        if (entry == null) return;

        SkinTextures skinTextures = entry.getSkinTextures();
        if (skinTextures == null) return;

        /*
         * Render2DEvent uses scaled GUI coordinates while the skin drawer
         * is affected by the window's framebuffer scale. Convert the
         * position and size by the same factor so the slider remains
         * visually consistent with the rest of the HUD.
         */
        double scaleFactor = mc.getWindow().getScaleFactor();

        int drawX = (int) Math.round(x / scaleFactor);
        int drawY = (int) Math.round(y / scaleFactor);

        // PlayerSkinDrawer ikut terkena framebuffer scale,
        // jadi size harus dikonversi juga.
        int drawSize = Math.max(
            1,
            (int) Math.round(size / scaleFactor)
        );

        PlayerSkinDrawer.draw(
            context,
            skinTextures,
            drawX,
            drawY,
            drawSize
        );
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

    private void showToastNotification(String title, String message) {
        SystemToast.show(
            mc.getToastManager(),
            SystemToast.Type.LOW_DISK_SPACE, // Menggunakan type unik agar tidak di-overwrite oleh SystemToast lain
            Text.literal(title),
            Text.literal(message)
        );
    }

    private void sendChatMessage(String name, boolean joined) {
        Formatting accentColor = joined ? Formatting.GREEN : Formatting.RED;
        String eventTag = joined ? "JOIN" : "QUIT";
        String actionText = joined ? "has joined" : "has left";

        Text chatMessage = Text.literal(" ")
            .append(Text.literal("[").formatted(Formatting.DARK_GRAY))
            .append(Text.literal("AVE").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD))
            .append(Text.literal("] ").formatted(Formatting.DARK_GRAY))
            .append(Text.literal("[").formatted(Formatting.DARK_GRAY))
            .append(Text.literal(eventTag).formatted(accentColor, Formatting.BOLD))
            .append(Text.literal("] ").formatted(Formatting.DARK_GRAY))
            .append(Text.literal("» ").formatted(Formatting.DARK_GRAY))
            .append(Text.literal(name).formatted(Formatting.WHITE, Formatting.BOLD))
            .append(Text.literal(" " + actionText + " the server.").formatted(Formatting.GRAY));

        mc.player.sendMessage(chatMessage, false);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (toastQueue.isEmpty()) {
            toastTickTimer = 0;
            return;
        }

        toastTickTimer++;

        // Kirim 1 Toast setiap interval TOAST_DELAY_TICKS terpenuhi
        if (toastTickTimer >= TOAST_DELAY_TICKS) {
            toastTickTimer = 0;
            Map.Entry<String, String> toastData = toastQueue.poll();
            if (toastData != null) {
                SystemToast.show(
                    mc.getToastManager(),
                    SystemToast.Type.LOW_DISK_SPACE,
                    Text.literal(toastData.getKey()),
                    Text.literal(toastData.getValue())
                );
            }
        }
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
        updateNotifications(online);
        updateFade(online, delta);

        float x = xPos.get().floatValue();
        float y = yPos.get().floatValue();
        float s = scale.get().floatValue();
        float r = cornerRadius.get().floatValue() * s;

        float baseEntryHeight = (compactMode.get() ? ENTRY_HEIGHT * 0.75F : ENTRY_HEIGHT) * s;
        float headSize = headSizeSetting.get().floatValue() * HEAD_RENDER_SCALE * s;

        // A player head must always fit completely inside its row.
        // The row grows with the configured head size instead of letting the
        // avatar spill outside the HUD.
        float rowHeight = Math.max(baseEntryHeight, headSize + 6F * s);
        float headSlotWidth = headSize + (8F * s);

        // Auto width calculation
        float width;

        if (autoWidth.get()) {
            float maxRowWidth = 0F;

            for (String raw : targetPlayers.get()) {
                String name = parseName(raw);
                String label = parseLabel(raw);

                float nameW = (float) TextRenderer.get().getWidth(name) * s;

                float labelW = 0F;
                if (label != null) {
                    labelW = (float) TextRenderer.get().getWidth(label) * s;
                    labelW += 8F * s;
                }

                float pingW = showPing.get()
                    ? 25F * s
                    : 0F;

                float rowWidth =
                    headSlotWidth
                        + 6F * s
                        + nameW
                        + (labelW > 0F ? labelW + 4F * s : 0F)
                        + pingW;

                maxRowWidth = Math.max(maxRowWidth, rowWidth);
            }

            float needed = (PADDING * 2F * s) + maxRowWidth;

            width = Math.max(
                BASE_WIDTH * s,
                needed
            );
        } else {
            width = BASE_WIDTH * s;
        }

        float header = HEADER_HEIGHT * s;
        float padding = PADDING * s;

        // Never make the scroll viewport shorter than one complete row.
        float maxHeight = Math.max(MAX_LIST_HEIGHT * s, rowHeight);

        float totalListHeight = 0F;
        for (String raw : targetPlayers.get()) {
            float a = fadeMap.getOrDefault(raw, 0F);
            totalListHeight += autoCompact.get() ? rowHeight * a : rowHeight;
        }

        float emptyStateHeight = EMPTY_STATE_HEIGHT * s;
        float contentHeight;

        if (online.isEmpty()) {
            // Give the empty-state text a little breathing room so
            // "Waiting..." never hangs outside the HUD.
            contentHeight = Math.max(
                emptyStateHeight,
                Math.min(totalListHeight, maxHeight)
            );
        } else {
            contentHeight = Math.max(
                rowHeight,
                Math.min(totalListHeight, maxHeight)
            );
        }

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
        float listHeight = contentHeight;

        double guiScaleFactor = mc.getWindow().getScaleFactor();
        int scissorX = (int) Math.round(x * guiScaleFactor);
        int scissorY = (int) Math.round((mc.getWindow().getScaledHeight() - (listStartY + listHeight)) * guiScaleFactor);
        int scissorW = (int) Math.round(width * guiScaleFactor);
        int scissorH = (int) Math.round(listHeight * guiScaleFactor);

        try {
            // Scissor is intentionally disabled for PlayerSkinDrawer compatibility.
            // Enable it only after the head positioning is verified.

            float currentY = listStartY - scrollOffset;
            boolean anyVisible = false;

            for (String raw : targetPlayers.get()) {
                float alpha = fadeMap.getOrDefault(raw, 0F);

                if (alpha > 0.001F) {
                    anyVisible = true;

                    if (currentY >= listStartY - rowHeight && currentY <= listStartY + listHeight) {
                        String name = parseName(raw);
                        String label = parseLabel(raw);

                        Color baseTextColor = textColor.get();
                        Color renderTextColor = new Color(baseTextColor.r, baseTextColor.g, baseTextColor.b, (int) (baseTextColor.a * alpha));
                        Color bulletColor = new Color(70, 255, 110, (int) (255 * alpha));

                        float slideOffset = slideAnimation.get() ? (1F - alpha) * -18F * s : 0F;
                        float entryX = x + slideOffset;

                        PlayerListEntry entry = findEntry(name);
                        boolean headDrawn = false;

                        // 1. Draw Skin Head
                        if (entry != null) {
                            try {
                                SkinTextures skinTextures = entry.getSkinTextures();

                                if (skinTextures != null) {
                                    float headX = entryX + padding + 2F * s;
                                    float headY = currentY + (rowHeight - headSize) / 2F;

                                    drawPlayerHead(
                                        event.drawContext,
                                        entry,
                                        headX,
                                        headY,
                                        headSize
                                    );

                                    headDrawn = true;
                                }
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }

                        // 2. Text Start Offset
                        float textStartX;
                        float textY = currentY + (rowHeight - 10F * s) / 2F;

                        if (headDrawn) {
                            // Keep the name a small distance to the right of the avatar.
                            float headX = entryX + padding + 2F * s;
                            textStartX = headX + headSize + 7F * s;
                        } else {
                            TextRenderer.get().render(
                                "●",
                                entryX + padding + 2F * s,
                                textY,
                                bulletColor,
                                true
                            );

                            textStartX = entryX + padding + 12F * s;
                        }

                        // 3. Player Name
                        TextRenderer.get().render(name, textStartX, textY, renderTextColor, true);
                        float nameWidth = (float) TextRenderer.get().getWidth(name) * s;

                        // 4. Badge Tag
                        if (label != null) {
                            float badgeX = textStartX + nameWidth + 5F * s;
                            float badgeWidth = (float) TextRenderer.get().getWidth(label) * s + 6F * s;
                            float badgeHeight = 10F * s;
                            float badgeR = 2.5F * s;

                            Color bgBadge = badgeColor.get();
                            Color renderBadgeBg = new Color(bgBadge.r, bgBadge.g, bgBadge.b, (int) (80 * alpha));
                            Color renderBadgeText = new Color(255, 220, 120, (int) (255 * alpha));

                            Renderer2D.COLOR.begin();
                            drawRoundedQuad(badgeX, textY, badgeWidth, badgeHeight, badgeR, renderBadgeBg);
                            Renderer2D.COLOR.render();

                            TextRenderer.get().render(label, badgeX + 3F * s, textY, renderBadgeText, true);
                        }

                        // 5. Ping Latency
                        if (showPing.get() && entry != null) {
                            int ping = entry.getLatency();
                            String pingStr = ping + "ms";
                            Color pingColor = ping < 100 ? new Color(100, 255, 100, (int) (200 * alpha)) :
                                ping < 200 ? new Color(255, 200, 80, (int) (200 * alpha)) :
                                new Color(255, 80, 80, (int) (200 * alpha));

                            float pingW = (float) TextRenderer.get().getWidth(pingStr) * s;
                            TextRenderer.get().render(pingStr, x + width - padding - pingW, textY, pingColor, true);
                        }
                    }
                }

                currentY += autoCompact.get() ? rowHeight * alpha : rowHeight;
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

                float emptyTextStartY = listStartY + 7F * s;

                TextRenderer.get().render(
                    line1,
                    cx1,
                    emptyTextStartY,
                    grayColor,
                    true
                );

                TextRenderer.get().render(
                    line2,
                    cx2,
                    emptyTextStartY + 16F * s,
                    new Color(120, 120, 135, 180),
                    true
                );
            }

        } finally {
            // Scissor intentionally disabled.
        }
    }
}
