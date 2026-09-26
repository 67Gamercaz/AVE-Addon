package com.ave.addon.mixins;

import com.ave.addon.modules.utility.AveReconnectButton;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameMenuScreen.class)
public abstract class PauseScreenMixin extends Screen {

    protected PauseScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void onInit(CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();

        // Abaikan jika di Singleplayer
        if (mc == null || mc.isInSingleplayer()) return;

        AveReconnectButton module = Modules.get().get(AveReconnectButton.class);
        if (module == null || !module.pauseScreenButton.get()) return;

        // Cari widget tombol Disconnect bawaan Minecraft
        for (ClickableWidget widget : this.children().stream().filter(c -> c instanceof ClickableWidget).map(c -> (ClickableWidget) c).toList()) {
            // Cek posisi dan tipe tombol Disconnect (biasanya di bagian paling bawah layar pause)
            if (widget.getMessage() != null && widget.getMessage().getString().contains("Disconnect")) {
                int buttonX = widget.getX() + widget.getWidth() + 4; // Di sebelah kanan tombol disconnect
                int buttonY = widget.getY();
                int buttonWidth = 20;
                int buttonHeight = widget.getHeight();

                // Tambahkan tombol 'R'
                this.addDrawableChild(
                    ButtonWidget.builder(Text.literal("R"), button -> {
                            if (!module.isActive()) {
                                module.toggle();
                            }
                        })
                        .dimensions(buttonX, buttonY, buttonWidth, buttonHeight)
                        .build()
                );
                break;
            }
        }
    }
}
