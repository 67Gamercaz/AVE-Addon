package com.ave.addon.mixins;

import com.ave.addon.modules.rendering.AveAnimateTrident;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {

    /** True jika HEAD renderFirstPersonItem melakukan push() pada render call ini. */
    @Unique
    private boolean ave$outerPushed = false;

    /** True jika HEAD renderItem (item-space) melakukan push() pada render call ini. */
    @Unique
    private boolean ave$innerPushed = false;

    /** True jika hand yang sedang dirender memakai mode ItemPivot. */
    @Unique
    private boolean ave$itemPivot = false;

    /** Hand yang sedang dirender oleh renderFirstPersonItem (dipakai oleh inject renderItem). */
    @Unique
    private Hand ave$currentHand = null;

    // ------------------------------------------------------------------
    // renderFirstPersonItem: dipanggil sekali per hand, berurutan (tidak bersarang)
    // ------------------------------------------------------------------

    @Inject(
        method = "renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V",
        at = @At("HEAD")
    )
    private void onRenderFirstPersonItem(
        AbstractClientPlayerEntity player,
        float tickDelta,
        float pitch,
        Hand hand,
        float swingProgress,
        ItemStack item,
        float equipProgress,
        MatrixStack matrices,
        OrderedRenderCommandQueue queue,
        int light,
        CallbackInfo ci
    ) {
        // Selalu mulai dari kondisi bersih untuk render call ini.
        ave$outerPushed = false;
        ave$innerPushed = false;
        ave$itemPivot = false;
        ave$currentHand = null;

        AveAnimateTrident module = Modules.get().get(AveAnimateTrident.class);
        if (module == null) return;

        // 1. Update state (berbasis waktu, aman dipanggil untuk mainhand maupun offhand).
        module.updateSmoothFactors();

        // 2. Cek state (murni, tidak mengubah apa pun).
        if (!module.shouldAnimateHand(hand)) return;

        // 3. Terapkan transform. Item di hand ini boleh apa saja (Trident, sword, shield, totem, ...).
        matrices.push();
        ave$outerPushed = true;
        ave$currentHand = hand;
        ave$itemPivot = module.usesItemPivot(hand);

        if (ave$itemPivot) {
            // ItemPivot: hanya POSISI di sini, di view-space (X = kanan, Y = atas, Z = mendekati kamera),
            // sebelum offset vanilla. Rotasi & skala diterapkan di onRenderItemHead supaya
            // berputar/membesar di titik item itu sendiri.
            matrices.translate(module.getPosX(hand), module.getPosY(hand), module.getPosZ(hand));
        } else {
            // Legacy: skala -> rotasi -> posisi, semuanya sebelum offset vanilla.
            matrices.scale(module.getScaleX(hand), module.getScaleY(hand), module.getScaleZ(hand));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(module.getRotX(hand)));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(module.getRotY(hand)));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(module.getRotZ(hand)));
            matrices.translate(module.getPosX(hand), module.getPosY(hand), module.getPosZ(hand));
        }
    }

    @Inject(
        method = "renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V",
        at = @At("RETURN")
    )
    private void onRenderFirstPersonItemReturn(
        AbstractClientPlayerEntity player,
        float tickDelta,
        float pitch,
        Hand hand,
        float swingProgress,
        ItemStack item,
        float equipProgress,
        MatrixStack matrices,
        OrderedRenderCommandQueue queue,
        int light,
        CallbackInfo ci
    ) {
        // Pop HANYA jika HEAD tadi memang push.
        if (ave$outerPushed) {
            matrices.pop();
        }
        ave$outerPushed = false;
        ave$innerPushed = false;
        ave$itemPivot = false;
        ave$currentHand = null;
    }

    // ------------------------------------------------------------------
    // renderItem (yang menggambar item itu sendiri, dipanggil di dalam renderFirstPersonItem
    // setelah vanilla selesai memposisikan item). Dipakai untuk rotasi & skala mode ItemPivot.
    // Tidak ada pengecekan jenis item.
    // ------------------------------------------------------------------

    @Inject(
        method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V",
        at = @At("HEAD")
    )
    private void onRenderItemHead(
        LivingEntity entity,
        ItemStack stack,
        ItemDisplayContext displayContext,
        MatrixStack matrices,
        OrderedRenderCommandQueue queue,
        int light,
        CallbackInfo ci
    ) {
        ave$innerPushed = false;

        if (!ave$outerPushed || !ave$itemPivot || ave$currentHand == null) return;

        AveAnimateTrident module = Modules.get().get(AveAnimateTrident.class);
        if (module == null) return;

        Hand hand = ave$currentHand;

        matrices.push();
        ave$innerPushed = true;

        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(module.getRotX(hand)));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(module.getRotY(hand)));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(module.getRotZ(hand)));
        matrices.scale(module.getScaleX(hand), module.getScaleY(hand), module.getScaleZ(hand));
    }

    @Inject(
        method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V",
        at = @At("RETURN")
    )
    private void onRenderItemReturn(
        LivingEntity entity,
        ItemStack stack,
        ItemDisplayContext displayContext,
        MatrixStack matrices,
        OrderedRenderCommandQueue queue,
        int light,
        CallbackInfo ci
    ) {
        if (ave$innerPushed) {
            matrices.pop();
            ave$innerPushed = false;
        }
    }
}
