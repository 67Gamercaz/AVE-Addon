package com.ave.addon.modules.movement;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.network.packet.c2s.play.VehicleMoveC2SPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class NoClipBoat extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgSprint = settings.createGroup("Sprint Boost");

    // --- GENERAL SETTINGS ---
    public final Setting<Double> horizontalSpeed = sgGeneral.add(new DoubleSetting.Builder()
        .name("horizontal-speed")
        .description("Base horizontal movement speed multiplier.")
        .defaultValue(1.0)
        .min(0.0)
        .sliderMin(0.0)
        .sliderMax(20.0)
        .decimalPlaces(2)
        .build()
    );

    public final Setting<Double> verticalSpeed = sgGeneral.add(new DoubleSetting.Builder()
        .name("vertical-speed")
        .description("Base vertical movement speed multiplier.")
        .defaultValue(0.5)
        .min(0.0)
        .sliderMin(0.0)
        .sliderMax(10.0)
        .decimalPlaces(2)
        .build()
    );

    // --- SPRINT SETTINGS ---
    public final Setting<Keybind> sprintKey = sgSprint.add(new KeybindSetting.Builder()
        .name("sprint-key")
        .description("Keybind to trigger sprint speed boost.")
        .defaultValue(Keybind.fromKey(GLFW.GLFW_KEY_GRAVE_ACCENT))
        .build()
    );

    public final Setting<Double> sprintHorizontalSpeed = sgSprint.add(new DoubleSetting.Builder()
        .name("sprint-horizontal-speed")
        .description("Extra horizontal speed added when holding sprint key.")
        .defaultValue(2.0)
        .min(0.0)
        .sliderMin(0.0)
        .sliderMax(30.0)
        .decimalPlaces(2)
        .build()
    );

    public final Setting<Double> sprintVerticalSpeed = sgSprint.add(new DoubleSetting.Builder()
        .name("sprint-vertical-speed")
        .description("Extra vertical speed added when holding sprint key.")
        .defaultValue(1.0)
        .min(0.0)
        .sliderMin(0.0)
        .sliderMax(15.0)
        .decimalPlaces(2)
        .build()
    );

    private BoatEntity lastBoat = null;

    public NoClipBoat(Category category) {
        super(category, "no-clip-boat", "Allows boat to clip through blocks seamlessly in Singleplayer & Multiplayer.");
    }

    @Override
    public void onActivate() {
        if (mc.isInSingleplayer()) {
            warning("No Clip Boat does not function properly in Singleplayer mode due to internal server physics. It works best on Multiplayer servers!");
        }
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;

        if (mc.player.hasVehicle()) {
            Entity vehicle = mc.player.getVehicle();

            if (vehicle instanceof BoatEntity boat) {
                lastBoat = boat;

                // Terapkan NoClip & Disable Gravity
                boat.noClip = true;
                boat.setNoGravity(true);

                boolean isSprinting = sprintKey.get().isPressed();

                double totalHorizontal = horizontalSpeed.get() + (isSprinting ? sprintHorizontalSpeed.get() : 0.0);
                double totalVertical = verticalSpeed.get() + (isSprinting ? sprintVerticalSpeed.get() : 0.0);

                double rad = Math.toRadians(mc.player.getYaw());
                double velX = 0;
                double velY = 0;
                double velZ = 0;

                // Input Arah Pergerakan Smooth Vector
                if (mc.options.forwardKey.isPressed()) {
                    velX -= Math.sin(rad) * totalHorizontal;
                    velZ += Math.cos(rad) * totalHorizontal;
                }
                if (mc.options.backKey.isPressed()) {
                    velX += Math.sin(rad) * totalHorizontal;
                    velZ -= Math.cos(rad) * totalHorizontal;
                }
                if (mc.options.leftKey.isPressed()) {
                    velX += Math.cos(rad) * totalHorizontal;
                    velZ += Math.sin(rad) * totalHorizontal;
                }
                if (mc.options.rightKey.isPressed()) {
                    velX -= Math.cos(rad) * totalHorizontal;
                    velZ -= Math.sin(rad) * totalHorizontal;
                }

                if (mc.options.jumpKey.isPressed()) {
                    velY += totalVertical;
                }
                if (mc.options.sneakKey.isPressed()) {
                    velY -= totalVertical;
                }

                // Kembangkan pergerakan via Velocity (menghilangkan rasa kaku)
                Vec3d targetVel = new Vec3d(velX, velY, velZ);
                boat.setVelocity(targetVel);

                // Hitung posisi baru berdasar velocity
                double newX = boat.getX() + targetVel.x;
                double newY = boat.getY() + targetVel.y;
                double newZ = boat.getZ() + targetVel.z;

                boat.setYaw(mc.player.getYaw());
                boat.setPosition(newX, newY, newZ);

                // FIX PLAYER TERSERET: Paksa update posisi & rotasi player secara presisi di setiap tick
                mc.player.setPosition(newX, newY + 0.3, newZ);

                // --- SINGLEPLAYER NOCLIP SYNC ---
                if (mc.isInSingleplayer()) {
                    MinecraftServer server = mc.getServer();
                    if (server != null) {
                        server.execute(() -> {
                            ServerWorld serverWorld = server.getWorld(mc.world.getRegistryKey());
                            if (serverWorld != null) {
                                Entity serverEntity = serverWorld.getEntity(boat.getUuid());
                                if (serverEntity instanceof BoatEntity sBoat) {
                                    sBoat.noClip = true;
                                    sBoat.setNoGravity(true);
                                    sBoat.setVelocity(targetVel);
                                    sBoat.refreshPositionAndAngles(newX, newY, newZ, mc.player.getYaw(), boat.getPitch());
                                }
                            }
                        });
                    }
                }
                // --- MULTIPLAYER NOCLIP VIA PACKET ---
                else if (mc.getNetworkHandler() != null && (velX != 0 || velY != 0 || velZ != 0)) {
                    mc.getNetworkHandler().sendPacket(new VehicleMoveC2SPacket(
                        new Vec3d(newX, newY, newZ),
                        mc.player.getYaw(),
                        boat.getPitch(),
                        boat.isOnGround()
                    ));
                }
            }
        } else {
            if (lastBoat != null) {
                resetBoatPhysics(lastBoat);
                lastBoat = null;
            }
        }
    }

    private void resetBoatPhysics(BoatEntity boat) {
        if (boat == null) return;

        boat.noClip = false;
        boat.setNoGravity(false);
        boat.setVelocity(Vec3d.ZERO);

        if (mc.isInSingleplayer() && mc.world != null) {
            MinecraftServer server = mc.getServer();
            if (server != null) {
                server.execute(() -> {
                    ServerWorld serverWorld = server.getWorld(mc.world.getRegistryKey());
                    if (serverWorld != null) {
                        Entity serverEntity = serverWorld.getEntity(boat.getUuid());
                        if (serverEntity instanceof BoatEntity sBoat) {
                            sBoat.noClip = false;
                            sBoat.setNoGravity(false);
                            sBoat.setVelocity(Vec3d.ZERO);
                        }
                    }
                });
            }
        }
    }

    @Override
    public void onDeactivate() {
        if (lastBoat != null) {
            resetBoatPhysics(lastBoat);
            lastBoat = null;
        } else if (mc.player != null && mc.player.hasVehicle()) {
            Entity vehicle = mc.player.getVehicle();
            if (vehicle instanceof BoatEntity boat) {
                resetBoatPhysics(boat);
            }
        }
    }
}
