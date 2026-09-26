package com.ave.addon.modules.misc;

import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.common.CommonPongC2SPacket;
import net.minecraft.network.packet.c2s.common.KeepAliveC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.TeleportConfirmC2SPacket;
import net.minecraft.text.Text;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;

@SuppressWarnings({"unused"})
public class AvePacketSendLimit extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgWhitelisting = settings.createGroup("Whitelisting");

    private static final long ONE_SECOND_NANO = 1_000_000_000L;
    private static final long CHAT_COOLDOWN_NANO = 2_000_000_000L;

    public enum StatusMode {
        None,
        Chat
    }

    // --- CONFIGURATIONS ---
    private final Setting<Integer> limitPacket = sgGeneral.add(new IntSetting.Builder()
        .name("limit-packet-send-to-server")
        .description("Maximum non-essential / other packets allowed per second.")
        .defaultValue(100)
        .min(1)
        .sliderMin(1)
        .sliderMax(500)
        .build()
    );

    private final Setting<Integer> waitUntil = sgGeneral.add(new IntSetting.Builder()
        .name("wait-until-packet-send-to")
        .description("Unthrottle only when other packet rate drops to or below this value.")
        .defaultValue(67)
        .min(1)
        .sliderMin(1)
        .sliderMax(500)
        .build()
    );

    private final Setting<Integer> maxMovePackets = sgGeneral.add(new IntSetting.Builder()
        .name("max-movement-packets-per-sec")
        .description("Maximum PlayerMove packets allowed per second.")
        .defaultValue(30)
        .min(1)
        .sliderMin(1)
        .sliderMax(100)
        .build()
    );

    // --- WHITELISTING / PACKET PICKER SETTINGS ---
    private final Setting<Set<Class<? extends Packet<?>>>> whitelistedPackets = sgWhitelisting.add(new PacketListSetting.Builder()
        .name("whitelisted-packets")
        .description("Specific C2S packets that must ALWAYS be sent to the server regardless of packet limits.")
        .build()
    );

    private final Setting<StatusMode> statusMode = sgGeneral.add(new EnumSetting.Builder<StatusMode>()
        .name("status-send-to")
        .description("Where to notify when packet limiting activates or deactivates.")
        .defaultValue(StatusMode.Chat)
        .build()
    );

    private final Setting<String> chatTextLimit = sgGeneral.add(new StringSetting.Builder()
        .name("chat-text-on-limit")
        .description("Chat message when packet limit is reached. Placeholders: {packet-sent}. Supports '&' colors.")
        .defaultValue("&cPacket Sent to Server was Limit! (Packet Sent: {packet-sent})")
        .visible(() -> statusMode.get() == StatusMode.Chat)
        .build()
    );

    private final Setting<String> chatTextNormal = sgGeneral.add(new StringSetting.Builder()
        .name("chat-text-on-active-again")
        .description("Chat message when packet count returns to normal. Placeholders: {packet-sent}. Supports '&' colors.")
        .defaultValue("&aPacket Sent was Normal again! (Packet Sent: {packet-sent})")
        .visible(() -> statusMode.get() == StatusMode.Chat)
        .build()
    );

    // Rate Tracking via Nano Timestamps (1 Second Rolling Window)
    private final Deque<Long> otherPacketTimestamps = new ArrayDeque<>();
    private final Deque<Long> movePacketTimestamps = new ArrayDeque<>();

    private boolean isThrottled = false;
    private long lastNotificationTime = 0L;

    public AvePacketSendLimit(Category category) {
        super(category, "ave-packet-send-limit", "Advanced client-side packet safety mechanism with independent movement, critical, packet picker whitelist, and general packet channels.");
    }

    @Override
    public void onActivate() {
        otherPacketTimestamps.clear();
        movePacketTimestamps.clear();
        isThrottled = false;
        lastNotificationTime = 0L;
    }

    @Override
    public void onDeactivate() {
        otherPacketTimestamps.clear();
        movePacketTimestamps.clear();
        isThrottled = false;
        lastNotificationTime = 0L;
    }

    private int getEffectiveWaitUntil() {
        return Math.min(waitUntil.get(), limitPacket.get());
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        long now = System.nanoTime();

        purgeOldTimestamps(otherPacketTimestamps, now);
        purgeOldTimestamps(movePacketTimestamps, now);

        int currentOtherRate = otherPacketTimestamps.size();

        if (isThrottled && currentOtherRate <= getEffectiveWaitUntil()) {
            isThrottled = false;
            notifyStatus(chatTextNormal.get(), currentOtherRate, now);
        }
    }

    @EventHandler
    private void onSendPacket(PacketEvent.Send event) {
        long now = System.nanoTime();

        purgeOldTimestamps(otherPacketTimestamps, now);
        purgeOldTimestamps(movePacketTimestamps, now);

        Packet<?> packet = event.packet;

        // 1. HARD CRITICAL & WHITELISTED PACKETS: Always Allow
        if (isHardCritical(packet) || isCustomWhitelisted(packet)) {
            return;
        }

        // 2. MOVEMENT PACKETS: Independent Sub-limiter
        if (packet instanceof PlayerMoveC2SPacket) {
            if (movePacketTimestamps.size() >= maxMovePackets.get()) {
                event.cancel();
                return;
            }
            movePacketTimestamps.addLast(now);
            return;
        }

        // 3. OTHER NON-ESSENTIAL PACKETS: Controlled by Global Throttle Channel
        int currentOtherRate = otherPacketTimestamps.size();

        if (currentOtherRate >= limitPacket.get()) {
            if (!isThrottled) {
                isThrottled = true;
                notifyStatus(chatTextLimit.get(), currentOtherRate + 1, now);
            }
            event.cancel();
        } else if (isThrottled) {
            event.cancel();
        } else {
            otherPacketTimestamps.addLast(now);
        }
    }

    private boolean isHardCritical(Packet<?> packet) {
        return packet instanceof KeepAliveC2SPacket
            || packet instanceof CommonPongC2SPacket
            || packet instanceof TeleportConfirmC2SPacket;
    }

    private boolean isCustomWhitelisted(Packet<?> packet) {
        Set<Class<? extends Packet<?>>> whitelist = whitelistedPackets.get();
        return whitelist != null && !whitelist.isEmpty() && whitelist.contains(packet.getClass());
    }

    private void purgeOldTimestamps(Deque<Long> timestamps, long currentTime) {
        while (!timestamps.isEmpty() && (currentTime - timestamps.peekFirst()) > ONE_SECOND_NANO) {
            timestamps.pollFirst();
        }
    }

    private void notifyStatus(String template, int packetRate, long currentTime) {
        if (statusMode.get() != StatusMode.Chat || mc.player == null) return;

        if (currentTime - lastNotificationTime < CHAT_COOLDOWN_NANO) return;

        String formatted = template.replace("{packet-sent}", String.valueOf(packetRate));
        String colored = applyLegacyColors(formatted);

        mc.player.sendMessage(Text.literal(colored), false);
        lastNotificationTime = currentTime;
    }

    private String applyLegacyColors(String text) {
        char[] chars = text.toCharArray();
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < chars.length; i++) {
            if (chars[i] == '&' && i + 1 < chars.length) {
                char code = Character.toLowerCase(chars[i + 1]);
                if ("0123456789abcdefklmnor".indexOf(code) != -1) {
                    sb.append("§").append(code);
                    i++;
                    continue;
                }
            }
            sb.append(chars[i]);
        }
        return sb.toString();
    }

    // --- PUBLIC DIAGNOSTICS GETTERS ---
    public int getOtherRate() {
        return otherPacketTimestamps.size();
    }

    public int getMoveRate() {
        return movePacketTimestamps.size();
    }

    public boolean isThrottled() {
        return isThrottled;
    }
}
