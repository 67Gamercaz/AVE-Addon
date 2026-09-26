package com.ave.addon.mixins;

import com.ave.addon.modules.rendering.AveGlint;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public class ItemStackMixin {

    /**
     * Memaksa/menonaktifkan glint sesuai mode yang dipilih di module Glint.
     * isHeld & isArmor dideteksi dengan mencocokkan instance stack terhadap
     * slot mainhand/offhand/armor milik client player (cocok untuk kebanyakan
     * kasus, walau tidak 100% akurat untuk stack di GUI/inventory lain).
     */
    @Inject(method = "hasGlint", at = @At("RETURN"), cancellable = true)
    private void ave$applyGlint(CallbackInfoReturnable<Boolean> cir) {
        if (Modules.get() == null) return;

        AveGlint module = Modules.get().get(AveGlint.class);
        if (module == null || !module.isActive()) return;

        ItemStack self = (ItemStack) (Object) this;
        boolean original = cir.getReturnValue();

        boolean isHeld = false;
        boolean isArmor = false;

        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player != null) {
            isHeld = self == player.getMainHandStack() || self == player.getOffHandStack();

            if (self == player.getEquippedStack(EquipmentSlot.HEAD)
                || self == player.getEquippedStack(EquipmentSlot.CHEST)
                || self == player.getEquippedStack(EquipmentSlot.LEGS)
                || self == player.getEquippedStack(EquipmentSlot.FEET)) {
                isArmor = true;
            }
        }

        boolean result = module.shouldApply(self, isHeld, isArmor, original);
        if (result != original) {
            cir.setReturnValue(result);
        }
    }
}
