package com.ave.addon.modules.movement;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.network.packet.c2s.play.VehicleMoveC2SPacket;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveNoClipBoat extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgControl = settings.createGroup("Control & Smoothness");
    private final SettingGroup sgSprint = settings.createGroup("Sprint Boost");
    private final SettingGroup sgRotation = settings.createGroup("Rotation");

    public enum MovementMode {
        Yaw,
        Camera3D
    }

    public enum RotationMode {
        Camera,
        Movement,
        Locked
    }

    // --- BOAT PICKER INITIALIZER ---
    private static final List<EntityType<?>> DEFAULT_BOATS = new ArrayList<>();
    static {
        Registries.ENTITY_TYPE.forEach(entityType -> {
            String path = Registries.ENTITY_TYPE.getId(entityType).getPath();
            if (path.contains("boat")) {
                DEFAULT_BOATS.add(entityType);
            }
        });
    }

    // --- GENERAL SETTINGS ---
    private final Setting<Set<EntityType<?>>> boats = sgGeneral.add(new EntityTypeListSetting.Builder()
        .name("boat-picker")
        .description("Select which types of boats this module will affect.")
        .filter(entityType -> Registries.ENTITY_TYPE.getId(entityType).getPath().contains("boat"))
        .defaultValue(DEFAULT_BOATS.toArray(new EntityType<?>[0]))
        .build()
    );

    private final Setting<MovementMode> movementMode = sgGeneral.add(new EnumSetting.Builder<MovementMode>()
        .name("movement-mode")
        .description("How the boat responds to movement keys and camera angles.")
        .defaultValue(MovementMode.Camera3D)
        .build()
    );

    private final Setting<Double> horizontalSpeed = sgGeneral.add(new DoubleSetting.Builder()
        .name("horizontal-speed")
        .description("Base horizontal movement speed.")
        .defaultValue(1.0)
        .min(0.0)
        .sliderMax(20.0)
        .build()
    );

    private final Setting<Double> verticalSpeed = sgGeneral.add(new DoubleSetting.Builder()
        .name("vertical-speed")
        .description("Base vertical movement speed.")
        .defaultValue(0.5)
        .min(0.0)
        .sliderMax(10.0)
        .build()
    );

    // --- CONTROL & SMOOTHNESS ---
    private final Setting<Double> smoothness = sgControl.add(new DoubleSetting.Builder()
        .name("smoothness")
        .description("Acceleration/Deceleration interpolation factor.")
        .defaultValue(0.2)
        .min(0.01)
        .max(1.0)
        .sliderMax(1.0)
        .decimalPlaces(2)
        .build()
    );

    private final Setting<Boolean> instantStop = sgControl.add(new BoolSetting.Builder()
        .name("instant-stop")
        .description("Immediately stops the boat when movement keys are released.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Keybind> downKey = sgControl.add(new KeybindSetting.Builder()
        .name("down-key")
        .description("Keybind to move the boat downwards.")
        .defaultValue(Keybind.fromKey(GLFW.GLFW_KEY_LEFT_CONTROL))
        .build()
    );

    // --- SPRINT SETTINGS ---
    private final Setting<Keybind> sprintKey = sgSprint.add(new KeybindSetting.Builder()
        .name("sprint-key")
        .description("Keybind to trigger sprint speed boost.")
        .defaultValue(Keybind.fromKey(GLFW.GLFW_KEY_GRAVE_ACCENT))
        .build()
    );

    private final Setting<Double> sprintMultiplier = sgSprint.add(new DoubleSetting.Builder()
        .name("sprint-multiplier")
        .description("Multiplier applied to speed when sprinting.")
        .defaultValue(2.0)
        .min(1.0)
        .sliderMax(10.0)
        .decimalPlaces(2)
        .build()
    );

    // --- ROTATION SETTINGS ---
    private final Setting<RotationMode> rotationMode = sgRotation.add(new EnumSetting.Builder<RotationMode>()
        .name("rotation-mode")
        .description("Controls how the boat rotates visually.")
        .defaultValue(RotationMode.Camera)
        .build()
    );

    private final Setting<Double> rotationSpeed = sgRotation.add(new DoubleSetting.Builder()
        .name("rotation-speed")
        .description("How quickly the boat rotates toward its movement direction.")
        .defaultValue(0.2)
        .min(0.01)
        .max(1.0)
        .sliderMax(1.0)
        .decimalPlaces(2)
        .visible(() -> rotationMode.get() == RotationMode.Movement)
        .build()
    );

    private BoatEntity lastBoat = null;
    private Vec3d currentVelocity = Vec3d.ZERO;
    private float lockedYaw = 0f;

    public AveNoClipBoat(Category category) {
        super(category, "ave-no-clip-boat", "Allows boats to fly seamlessly in 3D with smooth controls.");
    }

    public boolean isValidBoat(BoatEntity boat) {
        return boats.get().contains(boat.getType());
    }

    @Override
    public void onActivate() {
        lastBoat = null;
        currentVelocity = Vec3d.ZERO;
        lockedYaw = 0f;
    }

    @EventHandler
    private void onPreTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;

        if (mc.player.hasVehicle() && mc.player.getVehicle() instanceof BoatEntity boat) {
            if (!boats.get().contains(boat.getType())) {
                if (lastBoat != null) {
                    resetBoatPhysics(lastBoat);
                    lastBoat = null;
                    currentVelocity = Vec3d.ZERO;
                }
                return;
            }

            if (lastBoat != boat) {
                lastBoat = boat;
                lockedYaw = boat.getYaw();
            }

            // 1. Physics concern
            boat.noClip = true;
            boat.setNoGravity(true);

            boolean isSprinting = sprintKey.get().isPressed();
            double multiplier = isSprinting ? sprintMultiplier.get() : 1.0;
            double hSpeed = horizontalSpeed.get() * multiplier;
            double vSpeed = verticalSpeed.get() * multiplier;

            float yaw = mc.player.getYaw();
            float pitch = mc.player.getPitch();

            // 2. Input Handling
            double forward = 0;
            double strafe = 0;
            double upward = 0;

            if (mc.options.forwardKey.isPressed()) forward += 1.0;
            if (mc.options.backKey.isPressed()) forward -= 1.0;
            if (mc.options.leftKey.isPressed()) strafe += 1.0;
            if (mc.options.rightKey.isPressed()) strafe -= 1.0;
            if (mc.options.jumpKey.isPressed()) upward += 1.0;
            if (downKey.get().isPressed()) upward -= 1.0;

            // Normalisasi input diagonal
            Vec3d input = new Vec3d(strafe, 0, forward);
            if (input.lengthSquared() > 1) {
                input = input.normalize();
            }

            Vec3d targetVelocity;

            // 3. Movement Controller (Basis gerakan tetap independen dari rotasi perahu)
            if (movementMode.get() == MovementMode.Camera3D) {
                double radYaw = Math.toRadians(yaw);
                double radPitch = Math.toRadians(pitch);

                double dirX = -Math.sin(radYaw) * Math.cos(radPitch);
                double dirY = -Math.sin(radPitch);
                double dirZ = Math.cos(radYaw) * Math.cos(radPitch);

                Vec3d lookVec = new Vec3d(dirX, dirY, dirZ).normalize();
                Vec3d sideVec = new Vec3d(-Math.cos(radYaw), 0, -Math.sin(radYaw)).normalize();

                targetVelocity = new Vec3d(
                    (lookVec.x * input.z + sideVec.x * input.x) * hSpeed,
                    (lookVec.y * input.z) * hSpeed + (upward * vSpeed),
                    (lookVec.z * input.z + sideVec.z * input.x) * hSpeed
                );
            } else {
                double rad = Math.toRadians(yaw);

                double velX = (-Math.sin(rad) * input.z - Math.cos(rad) * input.x) * hSpeed;
                double velZ = (Math.cos(rad) * input.z - Math.sin(rad) * input.x) * hSpeed;

                targetVelocity = new Vec3d(velX, upward * vSpeed, velZ);
            }

            // 4. Smoothness / Interpolation (Lerp)
            if (targetVelocity.lengthSquared() == 0 && instantStop.get()) {
                currentVelocity = Vec3d.ZERO;
            } else {
                currentVelocity = currentVelocity.lerp(targetVelocity, smoothness.get());
            }

            boat.setVelocity(currentVelocity);

            // 5. Rotation Controller dengan Smooth Interpolation
            switch (rotationMode.get()) {
                case Camera -> boat.setYaw(yaw);
                case Movement -> {
                    if (currentVelocity.horizontalLengthSquared() > 0.001) {
                        float targetYaw = (float) Math.toDegrees(
                            Math.atan2(-currentVelocity.x, currentVelocity.z)
                        );
                        float currentYaw = boat.getYaw();
                        float newYaw = currentYaw + wrapDegrees(targetYaw - currentYaw) * rotationSpeed.get().floatValue();
                        boat.setYaw(newYaw);
                    }
                }
                case Locked -> boat.setYaw(lockedYaw);
            }

            // 6. Network Sync
            if (!mc.isInSingleplayer() && mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(new VehicleMoveC2SPacket(
                    new Vec3d(boat.getX(), boat.getY(), boat.getZ()),
                    boat.getYaw(),
                    boat.getPitch(),
                    boat.isOnGround()
                ));
            }
        } else if (lastBoat != null) {
            resetBoatPhysics(lastBoat);
            lastBoat = null;
            currentVelocity = Vec3d.ZERO;
        }
    }

    private float wrapDegrees(float degrees) {
        degrees %= 360.0f;
        if (degrees >= 180.0f) degrees -= 360.0f;
        if (degrees < -180.0f) degrees += 360.0f;
        return degrees;
    }

    private void resetBoatPhysics(BoatEntity boat) {
        if (boat == null) return;
        boat.noClip = false;
        boat.setNoGravity(false);
        boat.setVelocity(Vec3d.ZERO);
    }

    @Override
    public void onDeactivate() {
        if (lastBoat != null) {
            resetBoatPhysics(lastBoat);
            lastBoat = null;
        } else if (mc.player != null && mc.player.hasVehicle() && mc.player.getVehicle() instanceof BoatEntity boat) {
            resetBoatPhysics(boat);
        }
        currentVelocity = Vec3d.ZERO;
    }
}
