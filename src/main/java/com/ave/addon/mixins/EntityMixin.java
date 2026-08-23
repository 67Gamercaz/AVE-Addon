package com.ave.addon.mixins;

import com.ave.addon.modules.utility.AntiTrapPlus;
import com.ave.addon.modules.camera.FreecamPlus;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void onShouldRender(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        Entity entity = (Entity) (Object) this;
        if (AntiTrapPlus.shouldHideEntity(entity)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void onChangeLookDirection(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
        if (FreecamPlus.isActive && (Object) this == MinecraftClient.getInstance().player) {
            // FIX: Yaw ditambah, Pitch ditambah (menyesuaikan kontrol mouse Minecraft standar)
            FreecamPlus.targetTextYaw += (float) (cursorDeltaX * 0.15F);
            FreecamPlus.targetTextPitch += (float) (cursorDeltaY * 0.15F);

            // Clamp pitch agar kamera tidak berputar terbalik
            FreecamPlus.targetTextPitch = Math.max(-90.0F, Math.min(90.0F, FreecamPlus.targetTextPitch));

            ci.cancel();
        }
    }

    @Inject(method = "isSneaking", at = @At("HEAD"), cancellable = true)
    private void onIsSneaking(CallbackInfoReturnable<Boolean> cir) {
        if (FreecamPlus.isActive && (Object) this == MinecraftClient.getInstance().player) {
            cir.setReturnValue(false);
        }
    }
}
