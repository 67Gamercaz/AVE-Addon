package com.ave.addon.mixins;

import com.ave.addon.modules.camera.AveFreecam;
import com.ave.addon.modules.camera.AveFreelook;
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
        if (AveFreecam.isActive) {
            if (AveFreecam.cameraX == 0.0 && AveFreecam.cameraY == 0.0 && AveFreecam.cameraZ == 0.0) {
                AveFreecam.isActive = false;
                return;
            }

            this.thirdPerson = true;
            AveFreecam freecamMod = Modules.get().get(AveFreecam.class);

            if (AveFreecam.isReturning && freecamMod != null && freecamMod.cinematicReturn.get()) {
                Vec3d targetPos = focusedEntity.getCameraPosVec(tickDelta);
                float targetYaw = focusedEntity.getYaw(tickDelta);
                float targetPitch = focusedEntity.getPitch(tickDelta);

                // Menggunakan BASE_RETURN_SPEED
                AveFreecam.cameraX = MathHelper.lerp(AveFreecam.BASE_RETURN_SPEED, AveFreecam.cameraX, targetPos.x);
                AveFreecam.cameraY = MathHelper.lerp(AveFreecam.BASE_RETURN_SPEED, AveFreecam.cameraY, targetPos.y);
                AveFreecam.cameraZ = MathHelper.lerp(AveFreecam.BASE_RETURN_SPEED, AveFreecam.cameraZ, targetPos.z);

                AveFreecam.cameraYaw = MathHelper.lerpAngleDegrees(AveFreecam.BASE_RETURN_SPEED, AveFreecam.cameraYaw, targetYaw);
                AveFreecam.cameraPitch = MathHelper.lerpAngleDegrees(AveFreecam.BASE_RETURN_SPEED, AveFreecam.cameraPitch, targetPitch);

                setPos(new Vec3d(AveFreecam.cameraX, AveFreecam.cameraY, AveFreecam.cameraZ));
                setRotation(AveFreecam.cameraYaw, AveFreecam.cameraPitch);

                double dx = AveFreecam.cameraX - targetPos.x;
                double dy = AveFreecam.cameraY - targetPos.y;
                double dz = AveFreecam.cameraZ - targetPos.z;
                if ((dx * dx + dy * dy + dz * dz) < 0.0025) {
                    AveFreecam.isActive = false;
                    AveFreecam.isReturning = false;
                    this.thirdPerson = thirdPerson;
                }
            } else {
                if (AveFreecam.isReturning) {
                    AveFreecam.isActive = false;
                    AveFreecam.isReturning = false;
                    this.thirdPerson = thirdPerson;
                    return;
                }

                float smooth = freecamMod != null ? freecamMod.smoothFactor.get().floatValue() : 0.12f;

                AveFreecam.cameraX = MathHelper.lerp(smooth, AveFreecam.cameraX, AveFreecam.targetX);
                AveFreecam.cameraY = MathHelper.lerp(smooth, AveFreecam.cameraY, AveFreecam.targetY);
                AveFreecam.cameraZ = MathHelper.lerp(smooth, AveFreecam.cameraZ, AveFreecam.targetZ);

                AveFreecam.cameraYaw = MathHelper.lerpAngleDegrees(smooth, AveFreecam.cameraYaw, AveFreecam.targetTextYaw);
                AveFreecam.cameraPitch = MathHelper.lerp(smooth, AveFreecam.cameraPitch, AveFreecam.targetTextPitch);

                setPos(new Vec3d(AveFreecam.cameraX, AveFreecam.cameraY, AveFreecam.cameraZ));
                setRotation(AveFreecam.cameraYaw, AveFreecam.cameraPitch);
            }
            return;
        }

        // --- 2. FREELOOK PLUS LOGIC (DI BELAKANG PLAYER & ORBIT 360°) ---
        if (AveFreelook.isActive || AveFreelook.isTransitioning) {
            this.thirdPerson = true;
            AveFreelook freelookMod = Modules.get().get(AveFreelook.class);

            if (freelookMod != null) {
                float targetDist = freelookMod.cameraFar.get().floatValue();
                float currentDist = targetDist;
                float currentYaw = AveFreelook.cameraYaw;
                float currentPitch = AveFreelook.cameraPitch;

                // Transisi Smooth
                if (AveFreelook.isTransitioning) {
                    long elapsed = System.currentTimeMillis() - AveFreelook.transitionStartTime;
                    float duration = AveFreelook.isEntering
                        ? freelookMod.fadeOutDuration.get().floatValue()
                        : freelookMod.fadeInDuration.get().floatValue();

                    float progress = MathHelper.clamp((float) elapsed / (duration * 1000.0f), 0.0f, 1.0f);

                    if (AveFreelook.isEntering) {
                        currentDist = MathHelper.lerp(progress, 0.0f, targetDist);
                    } else {
                        currentDist = MathHelper.lerp(progress, targetDist, 0.0f);
                        currentYaw = MathHelper.lerpAngleDegrees(progress, AveFreelook.cameraYaw, focusedEntity.getYaw(tickDelta));
                        currentPitch = MathHelper.lerp(progress, AveFreelook.cameraPitch, focusedEntity.getPitch(tickDelta));

                        if (progress >= 1.0f) {
                            freelookMod.finishDeactivation();
                            return;
                        }
                    }

                    if (progress >= 1.0f && AveFreelook.isEntering) {
                        AveFreelook.isTransitioning = false;
                    }
                }

                // Eye Position MATA Player
                Vec3d eyePos = focusedEntity.getCameraPosVec(tickDelta);

                double yawRad = Math.toRadians(currentYaw);
                double pitchRad = Math.toRadians(currentPitch);

                double offsetX = Math.sin(yawRad) * Math.cos(pitchRad) * currentDist;
                double offsetY = Math.sin(pitchRad) * currentDist;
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
