package com.ave.addon.mixins;

import com.ave.addon.modules.camera.FreecamPlus;
import meteordevelopment.meteorclient.systems.modules.Modules;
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
            FreecamPlus freecam = Modules.get().get(FreecamPlus.class);

            // Cek apakah player harus tetap sneak saat Freecam+ aktif
            boolean shouldSneak = freecam != null && freecam.shouldBeSneaking();

            // Record PlayerInput di 1.21.11: (forward, backward, left, right, jump, sneak, sprint)
            // Mengunci semua input fisik player asli, TETAPI menyalurkan nilai sneak jika staySneak aktif.
            this.playerInput = new PlayerInput(false, false, false, false, false, shouldSneak, false);
        }
    }
}
