package com.ave.addon.mixins;

import com.ave.addon.modules.movement.AveNoClipBoat;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.BoatEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class BoatEntityMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void onEntityTick(CallbackInfo ci) {
        if ((Object) this instanceof BoatEntity boat) {
            AveNoClipBoat aveNoClipBoat = Modules.get().get(AveNoClipBoat.class);
            MinecraftClient mc = MinecraftClient.getInstance();

            // Cek apakah modul aktif dan player sedang menaiki perahu tersebut
            boolean isRidingThis = mc.player != null && mc.player.getVehicle() == boat;

            if (aveNoClipBoat != null && aveNoClipBoat.isActive() && isRidingThis && aveNoClipBoat.isValidBoat(boat)) {
                // Fisika NoClip & NoGravity di-handle penuh oleh Mixin
                boat.noClip = true;
                boat.setNoGravity(true);
            } else {
                // Kembalikan ke fisika normal jika modul mati atau perahu tidak dipilih di picker
                if (isRidingThis && aveNoClipBoat != null && !aveNoClipBoat.isActive()) {
                    boat.noClip = false;
                    boat.setNoGravity(false);
                }
            }
        }
    }
}
