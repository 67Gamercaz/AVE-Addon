package com.ave.addon.mixins;

import com.ave.addon.modules.camera.FreecamPlus;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public class ClientPlayerEntityMixin {

    @Inject(method = "isSneaking", at = @At("HEAD"), cancellable = true)
    private void ave$overrideSneaking(CallbackInfoReturnable<Boolean> cir) {
        FreecamPlus freecam = Modules.get().get(FreecamPlus.class);
        if (freecam != null && FreecamPlus.isActive && !FreecamPlus.isReturning) {
            cir.setReturnValue(freecam.shouldBeSneaking());
        }
    }
}
