package com.ave.addon.mixins;

import com.ave.addon.modules.movement.NoClipBoat;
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
            NoClipBoat noClipBoat = Modules.get().get(NoClipBoat.class);

            if (noClipBoat != null && noClipBoat.isActive()) {
                MinecraftClient mc = MinecraftClient.getInstance();

                // Hanya kunci properti fisik jika player sedang menaiki perahu
                if (mc.player != null && mc.player.getVehicle() == boat) {
                    boat.noClip = true;
                    boat.setNoGravity(true);
                }
            }
        }
    }
}
