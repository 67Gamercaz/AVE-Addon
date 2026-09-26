package com.ave.addon.mixins;

import com.ave.addon.modules.automation.AveAutoOrder;
import com.ave.addon.modules.automation.AveDropItemSpawner;
import com.ave.addon.modules.camera.AveScreenTweaks;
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

        // 1. SCREEN TWEAKS BUTTON (Drop All Internal Container)
        AveScreenTweaks tweaks = Modules.get().get(AveScreenTweaks.class);
        if (tweaks != null && tweaks.isActive() && tweaks.dropAllContainer.get()) {
            int buttonX = this.x + this.backgroundWidth - 62;
            int buttonY = this.y + 4;

            ButtonWidget dropAllBtn = ButtonWidget.builder(Text.of("§cDrop All"), button -> {
                tweaks.startDroppingContainerItems();
            }).dimensions(buttonX, buttonY, 58, 14).build();

            ((ScreenAccessor) this).invokeAddDrawableChild(dropAllBtn);
        }

        // Posisi dasar di sebelah kanan GUI Container
        int rightBaseX = this.x + this.backgroundWidth + 4;
        int currentY = this.y + 4;
        boolean isAutoOrderVisible = false;

        // 2. AUTO ORDER BUTTON
        AveAutoOrder autoOrder = Modules.get().get(AveAutoOrder.class);
        if (autoOrder != null && autoOrder.isActive() && autoOrder.enableButtonGui.get()) {
            isAutoOrderVisible = true;
            String label = autoOrder.isProcessRunning() ? "§a[ORDER: ON]" : "§c[ORDER: OFF]";

            ButtonWidget orderBtn = ButtonWidget.builder(Text.of(label), button -> {
                autoOrder.toggleProcess();
                button.setMessage(Text.of(autoOrder.isProcessRunning() ? "§a[ORDER: ON]" : "§c[ORDER: OFF]"));
            }).dimensions(rightBaseX, currentY, 80, 18).build();

            ((ScreenAccessor) this).invokeAddDrawableChild(orderBtn);

            // Geser posisi Y ke bawah untuk tombol berikutnya
            currentY += 22;
        }

        // 3. DROP ITEM SPAWNER BUTTON
        AveDropItemSpawner dropSpawner = Modules.get().get(AveDropItemSpawner.class);
        if (dropSpawner != null && dropSpawner.isActive() && dropSpawner.enableButtonGui.get()) {
            // Jika Auto Order aktif, currentY sudah bergeser ke bawah. Jika tidak, pakai posisi Y utama.
            int buttonY = currentY;
            String label = dropSpawner.isDroppingActive() ? "§a[DROP: ON]" : "§c[DROP: OFF]";

            ButtonWidget spawnerBtn = ButtonWidget.builder(Text.of(label), button -> {
                dropSpawner.toggleDropping();
                button.setMessage(Text.of(dropSpawner.isDroppingActive() ? "§a[DROP: ON]" : "§c[DROP: OFF]"));
            }).dimensions(rightBaseX, buttonY, 80, 18).build();

            ((ScreenAccessor) this).invokeAddDrawableChild(spawnerBtn);
        }
    }
}
