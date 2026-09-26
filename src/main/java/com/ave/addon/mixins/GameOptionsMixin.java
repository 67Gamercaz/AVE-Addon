package com.ave.addon.mixins;

import com.ave.addon.modules.rendering.AveDisableAO;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameOptions.class)
public abstract class GameOptionsMixin {

    @Shadow public abstract SimpleOption<Boolean> getAo();

    @Inject(method = "getAo", at = @At("HEAD"), cancellable = true)
    private void onGetAo(CallbackInfoReturnable<SimpleOption<Boolean>> cir) {
        if (Modules.get() != null && Modules.get().get(AveDisableAO.class) != null && Modules.get().get(AveDisableAO.class).isActive()) {
            // Override nilai SimpleOption agar bernilai false (Smooth Lighting Off)
            cir.setReturnValue(SimpleOption.ofBoolean("options.ao", false));
        }
    }
}
