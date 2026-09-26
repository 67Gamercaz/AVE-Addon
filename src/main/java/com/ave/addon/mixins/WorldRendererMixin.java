package com.ave.addon.mixins;

import com.ave.addon.modules.rendering.AveAnimateOutline;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin {

    /**
     * Sembunyikan Block Outline Vanilla jika AnimateOutline aktif
     */
    @Inject(method = "drawBlockOutline", at = @At("HEAD"), cancellable = true)
    private void onDrawBlockOutline(CallbackInfo ci) {
        AveAnimateOutline module = Modules.get().get(AveAnimateOutline.class);
        if (module != null && module.isActive()) {
            ci.cancel();
        }
    }
}
