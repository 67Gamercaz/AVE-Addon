package com.ave.addon.mixins;

import com.ave.addon.modules.camera.FreecamPlus;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {

    @Inject(method = "tick", at = @At("TAIL"))
    private void ave$cancelPhysicalInputs(CallbackInfo ci) {
        if (FreecamPlus.isActive && !FreecamPlus.isReturning) {
            // Di Minecraft 1.21.11, PlayerInput memuat semua status input:
            // (forward, backward, left, right, jump, sneak, sprint)
            this.playerInput = new PlayerInput(false, false, false, false, false, false, false);
        }
    }
}
