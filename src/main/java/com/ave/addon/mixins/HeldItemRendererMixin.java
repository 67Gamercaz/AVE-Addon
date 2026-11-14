package com.ave.addon.mixins;

import com.ave.addon.modules.movement.AveHandAnimation;
import com.ave.addon.modules.rendering.AveAnimateTrident;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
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
        ave$currentHand = hand;

        Modules modules = Modules.get();
        AveAnimateTrident tridentModule = modules.get(AveAnimateTrident.class);
        boolean animateTrident = tridentModule != null
            && modules.isActive(AveAnimateTrident.class);
        if (animateTrident) {
            tridentModule.updateSmoothFactors();
            animateTrident = tridentModule.shouldAnimateHand(hand);
        }

        if (!animateTrident) return;

        matrices.push();
        ave$outerPushed = true;

        if (animateTrident) {
            ave$itemPivot = tridentModule.usesItemPivot(hand);
        }

        if (animateTrident && ave$itemPivot) {
            // ItemPivot: hanya POSISI di sini, di view-space (X = kanan, Y = atas, Z = mendekati kamera),
            // sebelum offset vanilla. Rotasi & skala diterapkan di onRenderItemHead supaya
            // berputar/membesar di titik item itu sendiri.
            matrices.translate(tridentModule.getPosX(hand), tridentModule.getPosY(hand), tridentModule.getPosZ(hand));
        } else if (animateTrident) {
            // Legacy: skala -> rotasi -> posisi, semuanya sebelum offset vanilla.
            matrices.scale(tridentModule.getScaleX(hand), tridentModule.getScaleY(hand), tridentModule.getScaleZ(hand));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tridentModule.getRotX(hand)));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(tridentModule.getRotY(hand)));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tridentModule.getRotZ(hand)));
            matrices.translate(tridentModule.getPosX(hand), tridentModule.getPosY(hand), tridentModule.getPosZ(hand));
        }
    }

    @Inject(
        method = "swingArm(FLnet/minecraft/client/util/math/MatrixStack;ILnet/minecraft/util/Arm;)V",
        at = @At("TAIL")
    )
    private void onSwingArm(float swingProgress, MatrixStack matrices, int light, Arm arm, CallbackInfo ci) {
        Modules modules = Modules.get();
        if (!modules.isActive(AveHandAnimation.class)) return;

        AveHandAnimation animation = modules.get(AveHandAnimation.class);
        if (animation != null) animation.applySwingTransform(swingProgress, arm, matrices);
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

        if (ave$currentHand == null) return;

        Modules modules = Modules.get();
        AveAnimateTrident tridentModule = modules.get(AveAnimateTrident.class);
        boolean applyTridentPivot = ave$outerPushed && ave$itemPivot
            && tridentModule != null && modules.isActive(AveAnimateTrident.class);

        AveHandAnimation handAnimation = modules.get(AveHandAnimation.class);
        boolean applyAnubisPose = handAnimation != null
            && modules.isActive(AveHandAnimation.class)
            && handAnimation.getMode() == AveHandAnimation.Mode.Anubis
            && entity instanceof AbstractClientPlayerEntity;

        if (!applyTridentPivot && !applyAnubisPose) return;

        matrices.push();
        ave$innerPushed = true;

        if (applyAnubisPose) {
            handAnimation.applyTransform((AbstractClientPlayerEntity) entity, ave$currentHand, matrices);
        }

        if (applyTridentPivot) {
            Hand hand = ave$currentHand;
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tridentModule.getRotX(hand)));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(tridentModule.getRotY(hand)));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tridentModule.getRotZ(hand)));
            matrices.scale(tridentModule.getScaleX(hand), tridentModule.getScaleY(hand), tridentModule.getScaleZ(hand));
        }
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
