package com.ave.addon.mixins;

import com.ave.addon.gui.ReconnectScreen;
import com.ave.addon.modules.utility.AntiTrapPlus;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {

    @Shadow public HitResult crosshairTarget;
    @Shadow public Screen currentScreen;

    /**
     * 1. Reconnect Module: Intercept setScreen
     * Mencegah Vanilla memasang DisconnectedScreen saat ReconnectFakeWorldScreen sedang aktif.
     */
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void onSetScreen(Screen screen, CallbackInfo ci) {
        if (screen instanceof DisconnectedScreen && this.currentScreen instanceof ReconnectScreen) {
            ci.cancel();
        }
    }

    /**
     * 2. AntiTrap: Klik Kiri (Attack Interceptor)
     * Membatalkan serangan jika target crosshair adalah entity perangkap (misal Armor Stand).
     */
    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void onDoAttack(CallbackInfoReturnable<Boolean> cir) {
        if (crosshairTarget != null && crosshairTarget.getType() == HitResult.Type.ENTITY) {
            EntityHitResult entityHit = (EntityHitResult) crosshairTarget;
            if (AntiTrapPlus.shouldHideEntity(entityHit.getEntity())) {
                cir.setReturnValue(false);
            }
        }
    }

    /**
     * 3. AntiTrap: Klik Kanan (Interact / Use Item Interceptor)
     * Membelokkan crosshairTarget dari entity ke MISS/BlockHitResult agar penggunaan item (misal Ender Pearl) tetap tereksekusi.
     */
    @Inject(method = "doItemUse", at = @At("HEAD"))
    private void onDoItemUse(CallbackInfo ci) {
        if (crosshairTarget != null && crosshairTarget.getType() == HitResult.Type.ENTITY) {
            EntityHitResult entityHit = (EntityHitResult) crosshairTarget;

            if (AntiTrapPlus.shouldHideEntity(entityHit.getEntity())) {
                crosshairTarget = new BlockHitResult(entityHit.getPos(), Direction.UP, BlockPos.ORIGIN, false);
            }
        }
    }
}
