package com.ave.addon.mixins;

import com.ave.addon.modules.NoSignGuiModule;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.SignEditorOpenS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class ClientPlayNetworkHandlerMixin {

    @Inject(method = "onSignEditorOpen", at = @At("HEAD"), cancellable = true)
    private void onSignEditorOpen(SignEditorOpenS2CPacket packet, CallbackInfo ci) {
        if (Modules.get() == null) return;

        NoSignGuiModule module = Modules.get().get(NoSignGuiModule.class);

        if (module != null && module.isActive()) {
            MinecraftClient mc = MinecraftClient.getInstance();

            if (mc.world != null) {
                BlockEntity blockEntity = mc.world.getBlockEntity(packet.getPos());

                if (blockEntity instanceof SignBlockEntity sign) {
                    module.processSignData(sign);
                }
            }

            ci.cancel();
        }
    }
}
