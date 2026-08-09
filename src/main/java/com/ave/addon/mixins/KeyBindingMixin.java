package com.ave.addon.mixins;

import com.ave.addon.mixins.KeyBindingAccessor;
import com.ave.addon.modules.KeyResolutionOverrideModule;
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

        KeyResolutionOverrideModule module = Modules.get().get(KeyResolutionOverrideModule.class);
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
