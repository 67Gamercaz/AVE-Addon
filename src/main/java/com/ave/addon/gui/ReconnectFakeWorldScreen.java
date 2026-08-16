package com.ave.addon.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.network.CookieStorage;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;

import java.util.Map;

public class ReconnectFakeWorldScreen extends Screen {

    private final ServerInfo serverInfo;
    private final ServerAddress serverAddress;
    private int remainingTicks;
    private final String titleTpl;
    private final String subtitleTpl;
    private final String actionbarTpl;

    public ReconnectFakeWorldScreen(ServerInfo serverInfo, ServerAddress serverAddress, int delayReconnectTicks, String titleTpl, String subtitleTpl, String actionbarTpl) {
        super(Text.of("AVE Reconnect Screen"));
        this.serverInfo = serverInfo;
        this.serverAddress = serverAddress;
        this.remainingTicks = delayReconnectTicks;
        this.titleTpl = titleTpl;
        this.subtitleTpl = subtitleTpl;
        this.actionbarTpl = actionbarTpl;
    }

    @Override
    public void tick() {
        if (remainingTicks > 0) {
            remainingTicks--;
        } else {
            executeConnect();
        }
    }

    private void executeConnect() {
        if (client == null || serverInfo == null || serverAddress == null) return;

        // Pass 3 argumen sesuai parameter CookieStorage record 1.21.11
        CookieStorage emptyCookies = new CookieStorage(Map.of(), Map.of(), false);

        ConnectScreen.connect(
            new MultiplayerScreen(new TitleScreen()),
            client,
            serverAddress,
            serverInfo,
            false,
            emptyCookies
        );
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        String title = formatColorCodes(titleTpl);
        String subtitle = formatColorCodes(subtitleTpl).replace("{timer}", String.valueOf(remainingTicks));

        String ip = serverInfo != null ? serverInfo.address : "127.0.0.1";
        String port = "25565";
        if (ip.contains(":")) {
            String[] parts = ip.split(":");
            ip = parts[0];
            port = parts[1];
        }

        String actionbar = formatColorCodes(actionbarTpl)
            .replace("{server-ip}", ip)
            .replace("{port}", port);

        context.drawCenteredTextWithShadow(this.textRenderer, title, centerX, centerY - 25, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, subtitle, centerX, centerY - 5, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, actionbar, centerX, this.height - 40, 0xFFFFFFFF);
    }

    private String formatColorCodes(String input) {
        if (input == null) return "";
        return input.replace("&", "§");
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
