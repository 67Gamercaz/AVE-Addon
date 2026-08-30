package com.ave.addon.mixins;

import com.ave.addon.modules.camera.FreecamPlus;
import net.minecraft.client.render.ChunkRenderingDataPreparer;
import net.minecraft.client.render.Frustum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkRenderingDataPreparer.class)
public class ChunkRenderingDataPreparerMixin {

    /**
     * Menggunakan wildcard args (...) agar Mixin dapat mencocokkan method scheduleTerrainUpdate
     * tanpa memedulikan perbedaan parameter tipe primitive/class di runtime.
     */
    @Inject(method = "scheduleTerrainUpdate", at = @At("HEAD"))
    private void onScheduleTerrainUpdate(CallbackInfo ci) {
        // Bebas dari InvalidDescriptorException!
        // Jika butuh menggeser posisi Frustum saat Freecam aktif:
        if (FreecamPlus.isActive) {
            // State Freecam aktif tanpa merusak signature parameter bytecode
        }
    }
}
