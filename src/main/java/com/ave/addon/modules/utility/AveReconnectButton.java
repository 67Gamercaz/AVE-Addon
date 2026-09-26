package com.ave.addon.modules.utility;

import com.ave.addon.gui.ReconnectScreen;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.network.packet.c2s.common.KeepAliveC2SPacket;
import net.minecraft.text.Text;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveReconnectButton extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    // Configuration Settings
    public final Setting<Integer> delayDisconnect = sgGeneral.add(new IntSetting.Builder()
        .name("delay-disconnect")
        .description("Delay in ticks before disconnecting from the server.")
        .defaultValue(1)
        .min(1)
        .sliderMin(1)
        .sliderMax(100)
        .build()
    );

    public final Setting<Integer> delayReconnect = sgGeneral.add(new IntSetting.Builder()
        .name("delay-reconnect")
        .description("Delay in ticks before attempting to reconnect to the server (Set to 0 to reconnect instantly without HUD screen).")
        .defaultValue(60)
        .min(0)
        .sliderMin(0)
        .sliderMax(100)
        .build()
    );

    public final Setting<Boolean> pauseScreenButton = sgGeneral.add(new BoolSetting.Builder()
        .name("pause-screen-button")
        .description("Show a quick 'R' reconnect button on the Pause Menu (Esc).")
        .defaultValue(true)
        .build()
    );

    public final Setting<String> titleText = sgGeneral.add(new StringSetting.Builder()
        .name("title-text")
        .description("Text shown on Title during reconnect.")
        .defaultValue("&cAVE Addon")
        .build()
    );

    public final Setting<String> subtitleText = sgGeneral.add(new StringSetting.Builder()
        .name("subtitle-text")
        .description("Text shown on Subtitle during reconnect ({timer} replaced with remaining ticks).")
        .defaultValue("&7Reconnecting in &b{timer} &7Ticks...")
        .build()
    );

    public final Setting<String> actionbarText = sgGeneral.add(new StringSetting.Builder()
        .name("actionbar-text")
        .description("Text shown on Actionbar ({server-ip} and {port} replaced).")
        .defaultValue("&7Server: {server-ip}:{port}")
        .build()
    );

    private int disconnectTimer = 0;
    private ServerInfo savedServerInfo = null;
    private ServerAddress savedServerAddress = null;
    private boolean isBlockingKeepAlive = false;

    public AveReconnectButton(Category category) {
        super(category, "ave-reconnect", "Allows you to quickly reconnect! (Only works in server)");
    }

    @Override
    public void onActivate() {
        if (mc.player == null || mc.world == null) {
            toggle();
            return;
        }

        if (mc.isInSingleplayer()) {
            ChatUtils.error("§7[§cAVE§7] §cSorry!, this module does not work in singleplayer!");
            toggle();
            return;
        }

        if (mc.getCurrentServerEntry() != null) {
            this.savedServerInfo = mc.getCurrentServerEntry();
            this.savedServerAddress = ServerAddress.parse(savedServerInfo.address);
        }

        this.disconnectTimer = delayDisconnect.get();
        this.isBlockingKeepAlive = false;
    }

    @Override
    public void onDeactivate() {
        resetState();
    }

    @EventHandler
    private void onSendPacket(PacketEvent.Send event) {
        if (isBlockingKeepAlive && event.packet instanceof KeepAliveC2SPacket) {
            event.cancel();
        }
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (!isActive()) return;

        if (disconnectTimer > 0) {
            disconnectTimer--;
        } else {
            ServerInfo info = this.savedServerInfo;
            ServerAddress addr = this.savedServerAddress;
            int reconnectDelay = delayReconnect.get();
            String title = titleText.get();
            String subtitle = subtitleText.get();
            String actionbar = actionbarText.get();

            this.isBlockingKeepAlive = true;

            // Matikan modul
            toggle();

            // Lakukan Disconnect resmi
            if (mc.getNetworkHandler() != null && mc.getNetworkHandler().getConnection() != null) {
                mc.getNetworkHandler().getConnection().disconnect(Text.of("Reconnecting..."));
            }

            if (info != null && addr != null) {
                if (reconnectDelay == 0) {
                    // KONEKSI INSTAN (Tanpa HUD ReconnectScreen): Langsung ke ConnectScreen standar
                    ConnectScreen.connect(new MultiplayerScreen(new TitleScreen()), mc, addr, info, false, null);
                } else {
                    // KONEKSI DENGAN DELAY & HUD
                    mc.setScreen(new ReconnectScreen(info, addr, reconnectDelay, title, subtitle, actionbar));
                }
            }
        }
    }

    private void resetState() {
        this.disconnectTimer = 0;
        this.savedServerInfo = null;
        this.savedServerAddress = null;
        this.isBlockingKeepAlive = false;
    }
}
