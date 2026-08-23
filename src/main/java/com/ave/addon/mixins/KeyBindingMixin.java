package com.ave.addon.mixins;

import com.ave.addon.modules.deprecated.KeyResolutionOverride;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyBinding.class)
public abstract class KeyBindingMixin {

    @Inject(method = "getBoundKeyTranslationKey", at = @At("HEAD"), cancellable = true)
    private void onGetBoundKeyTranslationKey(CallbackInfoReturnable<String> cir) {
        if (Modules.get() == null) return;

        KeyResolutionOverride module = Modules.get().get(KeyResolutionOverride.class);
        if (module != null && module.isActive()) {

            // Panggil via Accessor agar TIDAK memicu method getBoundKeyTranslationKey() lagi
            String originalKey = ((KeyBindingAccessor) this).getTranslationKey();

            String override = module.getOverride(originalKey);

            if (override != null) {
                if (module.debugKeyResolution.get()) {
                    String msg = String.format("Key Resolution Detect!, '%s' -> '%s'", originalKey, override);
                    ChatUtils.info(msg);
                }

                cir.setReturnValue(override);
            }
        }
    }
}
