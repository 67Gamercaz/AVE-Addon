package com.ave.addon.mixins;

import net.minecraft.block.Blocks;
import net.minecraft.block.entity.CommandBlockBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ArmorStandEntity.class, priority = 1000)
public abstract class ArmorStandEntityMixin extends Entity {

    // Constructor stub wajib saat extends Entity di Mixin
    public ArmorStandEntityMixin(EntityType<?> type, World world) {
        super(type, world);
    }

    @Unique
    private boolean ave$commandBlockPlaced = false;

    // Direct injection ke method tick() yang diwarisi dari parent class Entity
    @Inject(method = "tick", at = @At("HEAD"), require = 0)
    private void onTick(CallbackInfo ci) {
        World world = this.getEntityWorld();

        // Pastikan hanya berjalan di Logical Server (Integrated Server / Singleplayer)
        if (world.isClient()) return;

        if (ave$commandBlockPlaced) return;

        // Cek penanda tag menggunakan API Entity.getCommandTags()
        if (this.getCommandTags().contains("AveCustomSpawner")) {
            BlockPos targetPos = this.getBlockPos().up(2);

            // Jika posisi target masih air/kosong, buat real Command Block
            if (world.getBlockState(targetPos).isAir()) {
                world.setBlockState(targetPos, Blocks.COMMAND_BLOCK.getDefaultState(), 3);

                if (world.getBlockEntity(targetPos) instanceof CommandBlockBlockEntity commandBlock) {
                    String command = this.hasCustomName() ? this.getCustomName().getString() : "";

                    commandBlock.getCommandExecutor().setCommand(command);
                    commandBlock.setAuto(this.getCommandTags().contains("AveAutoRun"));
                    commandBlock.markDirty();

                    world.updateListeners(targetPos, world.getBlockState(targetPos), world.getBlockState(targetPos), 3);
                }
            }

            ave$commandBlockPlaced = true;
        }
    }

}
