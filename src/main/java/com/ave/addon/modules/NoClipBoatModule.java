package com.ave.addon.modules;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.network.packet.c2s.play.VehicleMoveC2SPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class NoClipBoatModule extends Module {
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

    public NoClipBoatModule(Category category) {
        super(category, "No Clip Boat", "Allows boat to clip through blocks seamlessly in Singleplayer & Multiplayer.");
    }

    @Override
    public void onActivate() {
        if (mc.player == null) return;
        ChatUtils.info("§aNoClipBoat activated.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;

        if (mc.player.hasVehicle()) {
            Entity vehicle = mc.player.getVehicle();

            if (vehicle instanceof BoatEntity boat) {
                lastBoat = boat;

                // Set properti fisik di Client
                boat.noClip = true;
                boat.setNoGravity(true);
                boat.setVelocity(Vec3d.ZERO);

                boolean isSprinting = sprintKey.get().isPressed();

                double totalHorizontal = horizontalSpeed.get() + (isSprinting ? sprintHorizontalSpeed.get() : 0.0);
                double totalVertical = verticalSpeed.get() + (isSprinting ? sprintVerticalSpeed.get() : 0.0);

                double rad = Math.toRadians(mc.player.getYaw());
                double dx = 0;
                double dy = 0;
                double dz = 0;

                // Input Arah Pergerakan
                if (mc.options.forwardKey.isPressed()) {
                    dx -= Math.sin(rad) * totalHorizontal;
                    dz += Math.cos(rad) * totalHorizontal;
                }
                if (mc.options.backKey.isPressed()) {
                    dx += Math.sin(rad) * totalHorizontal;
                    dz -= Math.cos(rad) * totalHorizontal;
                }
                if (mc.options.leftKey.isPressed()) {
                    dx += Math.cos(rad) * totalHorizontal;
                    dz += Math.sin(rad) * totalHorizontal;
                }
                if (mc.options.rightKey.isPressed()) {
                    dx -= Math.cos(rad) * totalHorizontal;
                    dz -= Math.sin(rad) * totalHorizontal;
                }

                if (mc.options.jumpKey.isPressed()) {
                    dy += totalVertical;
                }
                if (mc.options.sneakKey.isPressed()) {
                    dy -= totalVertical;
                }

                // Kalkulasi Posisi Baru
                double newX = boat.getX() + dx;
                double newY = boat.getY() + dy;
                double newZ = boat.getZ() + dz;

                // Terapkan posisi ke Client Side
                boat.setYaw(mc.player.getYaw());
                boat.setPosition(newX, newY, newZ);

                // --- FIX SINGLEPLAYER NOCLIP ---
                if (mc.isInSingleplayer()) {
                    MinecraftServer server = mc.getServer();
                    if (server != null) {
                        server.execute(() -> {
                            // Dapatkan ServerWorld yang sesuai dengan dimensi player (Overworld/Nether/End)
                            ServerWorld serverWorld = server.getWorld(mc.world.getRegistryKey());
                            if (serverWorld != null) {
                                Entity serverEntity = serverWorld.getEntity(boat.getUuid());
                                if (serverEntity instanceof BoatEntity sBoat) {
                                    // Matikan gravitasi & matikan kolisi di SERVER side
                                    sBoat.noClip = true;
                                    sBoat.setNoGravity(true);
                                    sBoat.setVelocity(Vec3d.ZERO);

                                    // Paksa update posisi server ke koordinat tembus blok
                                    sBoat.refreshPositionAndAngles(newX, newY, newZ, mc.player.getYaw(), boat.getPitch());
                                }
                            }
                        });
                    }
                }
                // --- MULTIPLAYER NOCLIP VIA PACKET ---
                else if (mc.getNetworkHandler() != null && (dx != 0 || dy != 0 || dz != 0)) {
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

        // Reset Client Side
        boat.noClip = false;
        boat.setNoGravity(false);
        boat.setVelocity(Vec3d.ZERO);

        // Reset Server Side jika Singleplayer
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
