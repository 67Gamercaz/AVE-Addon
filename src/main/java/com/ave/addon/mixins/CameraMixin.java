package com.ave.addon.mixins;

import com.ave.addon.modules.FreecamPlus;
import com.ave.addon.modules.FreelookPlus;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Camera.class, priority = 2000)
public abstract class CameraMixin {
    @Shadow protected abstract void setPos(Vec3d pos);
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow private boolean thirdPerson;

    @Inject(method = "update", at = @At("TAIL"))
    private void onUpdate(World world, Entity focusedEntity, boolean thirdPerson, boolean inverted, float tickDelta, CallbackInfo ci) {
        // --- 1. FREECAM PLUS LOGIC ---
        if (FreecamPlus.isActive) {
            if (FreecamPlus.cameraX == 0.0 && FreecamPlus.cameraY == 0.0 && FreecamPlus.cameraZ == 0.0) {
                FreecamPlus.isActive = false;
                return;
            }

            this.thirdPerson = true;
            FreecamPlus freecamMod = Modules.get().get(FreecamPlus.class);

            if (FreecamPlus.isReturning && freecamMod != null && freecamMod.cinematicReturn.get()) {
                Vec3d targetPos = focusedEntity.getCameraPosVec(tickDelta);
                float targetYaw = focusedEntity.getYaw(tickDelta);
                float targetPitch = focusedEntity.getPitch(tickDelta);

                FreecamPlus.cameraX = MathHelper.lerp(FreecamPlus.RETURN_SPEED, FreecamPlus.cameraX, targetPos.x);
                FreecamPlus.cameraY = MathHelper.lerp(FreecamPlus.RETURN_SPEED, FreecamPlus.cameraY, targetPos.y);
                FreecamPlus.cameraZ = MathHelper.lerp(FreecamPlus.RETURN_SPEED, FreecamPlus.cameraZ, targetPos.z);

                FreecamPlus.cameraYaw = MathHelper.lerpAngleDegrees(FreecamPlus.RETURN_SPEED, FreecamPlus.cameraYaw, targetYaw);
                FreecamPlus.cameraPitch = MathHelper.lerpAngleDegrees(FreecamPlus.RETURN_SPEED, FreecamPlus.cameraPitch, targetPitch);

                setPos(new Vec3d(FreecamPlus.cameraX, FreecamPlus.cameraY, FreecamPlus.cameraZ));
                setRotation(FreecamPlus.cameraYaw, FreecamPlus.cameraPitch);

                double dx = FreecamPlus.cameraX - targetPos.x;
                double dy = FreecamPlus.cameraY - targetPos.y;
                double dz = FreecamPlus.cameraZ - targetPos.z;
                if ((dx * dx + dy * dy + dz * dz) < 0.0025) {
                    FreecamPlus.isActive = false;
                    FreecamPlus.isReturning = false;
                    this.thirdPerson = thirdPerson;
                }
            } else {
                if (FreecamPlus.isReturning) {
                    FreecamPlus.isActive = false;
                    FreecamPlus.isReturning = false;
                    this.thirdPerson = thirdPerson;
                    return;
                }

                float smooth = freecamMod != null ? freecamMod.smoothFactor.get().floatValue() : 0.12f;

                FreecamPlus.cameraX = MathHelper.lerp(smooth, FreecamPlus.cameraX, FreecamPlus.targetX);
                FreecamPlus.cameraY = MathHelper.lerp(smooth, FreecamPlus.cameraY, FreecamPlus.targetY);
                FreecamPlus.cameraZ = MathHelper.lerp(smooth, FreecamPlus.cameraZ, FreecamPlus.targetZ);

                FreecamPlus.cameraYaw = MathHelper.lerpAngleDegrees(smooth, FreecamPlus.cameraYaw, FreecamPlus.targetTextYaw);
                FreecamPlus.cameraPitch = MathHelper.lerp(smooth, FreecamPlus.cameraPitch, FreecamPlus.targetTextPitch);

                setPos(new Vec3d(FreecamPlus.cameraX, FreecamPlus.cameraY, FreecamPlus.cameraZ));
                setRotation(FreecamPlus.cameraYaw, FreecamPlus.cameraPitch);
            }
            return;
        }

        // --- 2. FREELOOK PLUS LOGIC (DI BELAKANG PLAYER & ORBIT 360°) ---
        if (FreelookPlus.isActive || FreelookPlus.isTransitioning) {
            this.thirdPerson = true;
            FreelookPlus freelookMod = Modules.get().get(FreelookPlus.class);

            if (freelookMod != null) {
                float targetDist = freelookMod.cameraFar.get().floatValue();
                float currentDist = targetDist;
                float currentYaw = FreelookPlus.cameraYaw;
                float currentPitch = FreelookPlus.cameraPitch;

                // Transisi Smooth
                if (FreelookPlus.isTransitioning) {
                    long elapsed = System.currentTimeMillis() - FreelookPlus.transitionStartTime;
                    float duration = FreelookPlus.isEntering
                        ? freelookMod.fadeOutDuration.get().floatValue()
                        : freelookMod.fadeInDuration.get().floatValue();

                    float progress = MathHelper.clamp((float) elapsed / (duration * 1000.0f), 0.0f, 1.0f);

                    if (FreelookPlus.isEntering) {
                        currentDist = MathHelper.lerp(progress, 0.0f, targetDist);
                    } else {
                        currentDist = MathHelper.lerp(progress, targetDist, 0.0f);
                        currentYaw = MathHelper.lerpAngleDegrees(progress, FreelookPlus.cameraYaw, focusedEntity.getYaw(tickDelta));
                        currentPitch = MathHelper.lerp(progress, FreelookPlus.cameraPitch, focusedEntity.getPitch(tickDelta));

                        if (progress >= 1.0f) {
                            freelookMod.finishDeactivation();
                            return;
                        }
                    }

                    if (progress >= 1.0f && FreelookPlus.isEntering) {
                        FreelookPlus.isTransitioning = false;
                    }
                }

                // Eye Position MATA Player
                Vec3d eyePos = focusedEntity.getCameraPosVec(tickDelta);

                double yawRad = Math.toRadians(currentYaw);
                double pitchRad = Math.toRadians(currentPitch);

                // FIX PIT CH & DIRECTION CALCULATIONS:
                // Minecraft yaw 0 = South (+Z), 90 = West (-X).
                double offsetX = Math.sin(yawRad) * Math.cos(pitchRad) * currentDist;
                double offsetY = Math.sin(pitchRad) * currentDist; // Dihapus tanda minus (-) agar tidak terbalik saat mengadah/menunduk
                double offsetZ = -Math.cos(yawRad) * Math.cos(pitchRad) * currentDist;

                Vec3d cameraTarget = eyePos.add(offsetX, offsetY, offsetZ);

                // Raycast Anti Tembus Blok
                if (!freelookMod.cameraClip.get()) {
                    BlockHitResult hit = world.raycast(new RaycastContext(
                        eyePos,
                        cameraTarget,
                        RaycastContext.ShapeType.VISUAL,
                        RaycastContext.FluidHandling.NONE,
                        focusedEntity
                    ));

                    if (hit.getType() != HitResult.Type.MISS) {
                        cameraTarget = hit.getPos();
                    }
                }

                // Terakhir set rotasi & posisi
                setRotation(currentYaw, currentPitch);
                setPos(cameraTarget);
            }
        }
    }
}
