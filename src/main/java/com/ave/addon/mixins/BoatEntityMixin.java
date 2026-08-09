package com.ave.addon.mixins;

import com.ave.addon.modules.NoClipBoatModule;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class BoatEntityMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void onEntityTick(CallbackInfo ci) {
        if ((Object) this instanceof BoatEntity boat) {
            NoClipBoatModule noClipBoat = Modules.get().get(NoClipBoatModule.class);

            if (noClipBoat != null && noClipBoat.isActive()) {
                boat.noClip = true;
                boat.setNoGravity(true); // Matikan gravitasi perahu

                MinecraftClient mc = MinecraftClient.getInstance();

                // Hanya tahan posisi Y jika player sedang menaiki perahu ini
                if (mc.player != null && mc.player.getVehicle() == boat) {
                    Vec3d vel = boat.getVelocity();
                    double yVel = 0.0;

                    // Naik jika pencet JUMP (Space)
                    if (mc.options.jumpKey.isPressed()) {
                        yVel = 0.3;
                    }
                    // Turun jika pencet Sprint (Ctrl)
                    else if (mc.options.sprintKey.isPressed()) {
                        yVel = -0.3;
                    }

                    // Kunci velocity Y agar tidak terus jatuh meluncur ke Void!
                    boat.setVelocity(vel.x, yVel, vel.z);
                }
            }
        }
    }
}
