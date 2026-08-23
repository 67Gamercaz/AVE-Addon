package com.ave.addon.mixins;

import com.ave.addon.modules.camera.ScreenTweaks;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {
    @Shadow protected int x;
    @Shadow protected int y;
    @Shadow protected int backgroundWidth;

    @Inject(method = "init", at = @At("TAIL"))
    private void onInit(CallbackInfo ci) {
        if ((Object) this instanceof InventoryScreen) return;

        ScreenTweaks module = Modules.get().get(ScreenTweaks.class);
        if (module != null && module.isActive() && module.dropAllContainer.get()) {

            int buttonX = this.x + this.backgroundWidth - 62;
            int buttonY = this.y + 4;

            ButtonWidget dropAllBtn = ButtonWidget.builder(Text.of("§cDrop All"), button -> {
                module.startDroppingContainerItems();
            }).dimensions(buttonX, buttonY, 58, 14).build();

            ((ScreenAccessor) this).invokeAddDrawableChild(dropAllBtn);
        }
    }
}
