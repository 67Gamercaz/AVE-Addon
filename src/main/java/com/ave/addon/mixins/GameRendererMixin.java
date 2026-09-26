package com.ave.addon.mixins;

import com.ave.addon.modules.camera.AveScreenTweaks;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {

    /**
     * Memodifikasi Proyeksi Kamera 3D World (Width & Height Independen) dari Center Pivot.
     * UI/HUD/ClickGUI tetap 100% normal dan tidak ikut terdistorsi.
     */
    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"), cancellable = true)
    private void onGetBasicProjectionMatrix(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        if (Modules.get() == null) return;

        AveScreenTweaks module = Modules.get().get(AveScreenTweaks.class);
        if (module != null && module.isActive() && module.customResolution.get()) {

            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.getWindow() == null) return;

            float targetW = module.widthSetting.get().floatValue();
            float targetH = module.heightSetting.get().floatValue();

            int realWidth = mc.getWindow().getFramebufferWidth();
            int realHeight = mc.getWindow().getFramebufferHeight();

            if (realWidth <= 0 || realHeight <= 0 || targetW <= 0 || targetH <= 0) return;

            // Base Native Aspect vs Custom Target Dimensions
            float defaultW = 1920.0f;
            float defaultH = 1080.0f;

            // Hitung rasio perubahan independen untuk Width dan Height
            float scaleX = targetW / defaultW;
            float scaleY = targetH / defaultH;

            // Normalisasi agar perubahan skala seimbang terhadap resolusi monitor fisik
            float nativeAspect = (float) realWidth / (float) realHeight;
            float customAspect = targetW / targetH;

            // Dapatkan matriks proyeksi kamera bawaan
            Matrix4f matrix = new Matrix4f(cir.getReturnValue());

            // Skalakan sumbu X dan sumbu Y secara presisi dari pusat (Center Pivot)
            float finalScaleX = (customAspect / nativeAspect) * (defaultH / targetH);
            float finalScaleY = 1.0f / scaleY;

            matrix.scale(finalScaleX, finalScaleY, 1.0f);

            // Return matriks kamera world
            cir.setReturnValue(matrix);
        }
    }
}
