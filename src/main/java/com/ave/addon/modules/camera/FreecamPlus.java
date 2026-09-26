package com.ave.addon.modules.camera;

import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.ChunkOcclusionEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class FreecamPlus extends Module {
    // --- CONSTANTS ---
    public static final float BASE_RETURN_SPEED = 0.15f;
    private static final double MOVEMENT_SCALE = 0.25;
    private static final int ESP_FILL_ALPHA = 40;
    private static final float TRACER_RADIUS = 45.0f;
    private static final float TRACER_SIZE = 8.0f;

    // --- CAMERA STATE ---
    public static double cameraX, cameraY, cameraZ;
    public static float cameraYaw, cameraPitch;

    public static double targetX, targetY, targetZ;
    public static float targetTextYaw, targetTextPitch;

    public static boolean isActive = false;
    public static boolean isReturning = false;

    // Tambahkan di dalam kelas FreecamPlus.java:
    public static boolean isFreecamActive() {
        return isActive && !isReturning;
    }

    private RegistryKey<World> lastDimension;

    // Adaptive Return Acceleration state for fast-moving targets (e.g. Elytra)
    private float returnProgressFactor = 0.0f;

    // --- SETTINGS GROUPS ---
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgVisuals = settings.createGroup("Body Visuals");
    private final SettingGroup sgUtility = settings.createGroup("Utility");

    // --- GENERAL SETTINGS ---
    public final Setting<Double> speed = sgGeneral.add(new DoubleSetting.Builder()
        .name("speed")
        .description("Freecam movement speed.")
        .defaultValue(0.85)
        .min(0.00)
        .max(25.00)
        .sliderMax(25.00)
        .build()
    );

    public final Setting<Double> sprintSpeed = sgGeneral.add(new DoubleSetting.Builder()
        .name("sprint-speed")
        .description("Freecam speed while holding Left Ctrl.")
        .defaultValue(1.25)
        .min(0.00)
        .max(25.00)
        .sliderMax(25.00)
        .build()
    );

    public final Setting<Double> smoothFactor = sgGeneral.add(new DoubleSetting.Builder()
        .name("smoothness")
        .description("Roblox-like tween smoothness value. Lower = smoother.")
        .defaultValue(0.12)
        .min(0.01)
        .max(1.00)
        .sliderMax(1.00)
        .build()
    );

    // --- VISUAL SETTINGS ---
    public final Setting<Boolean> espSelf = sgVisuals.add(new BoolSetting.Builder()
        .name("esp-self")
        .description("Renders a bounding box ESP around your real body position.")
        .defaultValue(true)
        .build()
    );

    public final Setting<SettingColor> selfEspColor = sgVisuals.add(new ColorSetting.Builder()
        .name("esp-color")
        .description("Color for your body ESP box.")
        .defaultValue(new SettingColor(0, 255, 200, 255))
        .visible(espSelf::get)
        .build()
    );

    public final Setting<Boolean> tracerSelf = sgVisuals.add(new BoolSetting.Builder()
        .name("tracer-self")
        .description("Displays a HUD arrow pointing back to your real body.")
        .defaultValue(true)
        .build()
    );

    public final Setting<SettingColor> selfTracerColor = sgVisuals.add(new ColorSetting.Builder()
        .name("tracer-color")
        .description("Color for the body tracer indicator arrow.")
        .defaultValue(new SettingColor(0, 255, 200, 255))
        .visible(tracerSelf::get)
        .build()
    );

    // --- UTILITY SETTINGS ---
    public final Setting<Boolean> staySneak = sgUtility.add(new BoolSetting.Builder()
        .name("stay-sneak")
        .description("Forces player body to remain in sneaking pose during freecam. If off, player remains standing.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> reloadChunk = sgUtility.add(new BoolSetting.Builder()
        .name("reload-chunk")
        .description("Reloads world chunks on activation and deactivation to fix rendering glitches.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> disableOnDimensionChange = sgUtility.add(new BoolSetting.Builder()
        .name("disable-on-dimension-change")
        .description("Automatically disables Freecam after the player enters a different dimension.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> disableOnDamage = sgUtility.add(new BoolSetting.Builder()
        .name("disable-on-damage")
        .description("Disables Freecam when the player takes any damage.")
        .defaultValue(false)
        .build()
    );

    public final Setting<Boolean> disableOnPlayerDetection = sgUtility.add(new BoolSetting.Builder()
        .name("disable-on-player-detection")
        .description("Disables Freecam when another player is detected.")
        .defaultValue(false)
        .build()
    );

    public final Setting<String> customChat = sgUtility.add(new StringSetting.Builder()
        .name("custom-chat")
        .description("Displays a customizable chat notification when one or more players are detected.")
        .defaultValue("A player was detected: %player_name%")
        .build()
    );

    public final Setting<Boolean> cinematicReturn = sgUtility.add(new BoolSetting.Builder()
        .name("cinematic-return")
        .description("Smoothly glides the camera back to the player on deactivation.")
        .defaultValue(false)
        .build()
    );

    public FreecamPlus(Category category) {
        super(category, "Freecam+", "Freecam like Krypton Client!");
    }

    private boolean wasSneakingOnActivate = false;

    @Override
    public void onActivate() {
        if (mc.player == null || mc.world == null) return;

        if (FreelookPlus.isActive) {
            warning("Please disable Freelook+ first!");
            toggle();
            return;
        }

        // Simpan status apakah player sedang sneak pas Freecam dinyalakan
        wasSneakingOnActivate = mc.player.isSneaking();

        resetPositionsToPlayer();

        lastDimension = mc.world.getRegistryKey();
        isReturning = false;
        isActive = true;
        returnProgressFactor = 0.0f;

        if (reloadChunk.get() && mc.worldRenderer != null) {
            mc.worldRenderer.reload();
        }
    }

    @Override
    public void onDeactivate() {
        if (cinematicReturn.get() && mc.player != null) {
            isReturning = true;
            returnProgressFactor = 0.0f;
        } else {
            isActive = false;
            isReturning = false;
        }

        if (reloadChunk.get() && mc.worldRenderer != null) {
            mc.worldRenderer.reload();
        }
    }

    public boolean shouldBeSneaking() {
        return isActive && !isReturning && staySneak.get() && wasSneakingOnActivate;
    }

    @EventHandler
    private void onGameJoined(GameJoinedEvent event) {
        forceResetModule();
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent event) {
        forceResetModule();
    }

    private void forceResetModule() {
        isActive = false;
        isReturning = false;
        if (this.isActive()) {
            this.toggle();
        }
    }

    private void resetPositionsToPlayer() {
        if (mc.player == null) return;

        targetX = mc.player.getX();
        targetY = mc.player.getEyeY();
        targetZ = mc.player.getZ();

        cameraX = targetX;
        cameraY = targetY;
        cameraZ = targetZ;

        targetTextYaw = mc.player.getYaw();
        targetTextPitch = mc.player.getPitch();

        cameraYaw = targetTextYaw;
        cameraPitch = targetTextPitch;
    }

    public static void updateMouseRotation(double yawDelta, double pitchDelta) {
        if (!isActive || isReturning) return;

        targetTextYaw += (float) (yawDelta * 0.15);
        targetTextPitch = MathHelper.clamp(targetTextPitch + (float) (pitchDelta * 0.15), -90.0f, 90.0f);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.world == null || !isActive) return;

        if (!isReturning) {
            if (staySneak.get()) {
                mc.player.setSneaking(true);
            }
        }

        if (isReturning) {
            double headX = mc.player.getX();
            double headY = mc.player.getEyeY();
            double headZ = mc.player.getZ();

            double distSq = Math.pow(cameraX - headX, 2) + Math.pow(cameraY - headY, 2) + Math.pow(cameraZ - headZ, 2);

            returnProgressFactor += 0.02f;
            float dynamicReturnSpeed = BASE_RETURN_SPEED + returnProgressFactor;

            if (distSq > 100.0) {
                dynamicReturnSpeed += 0.25f;
            }

            double lerpFactor = MathHelper.clamp(dynamicReturnSpeed, 0.0f, 1.0f);

            cameraX = MathHelper.lerp(lerpFactor, cameraX, headX);
            cameraY = MathHelper.lerp(lerpFactor, cameraY, headY);
            cameraZ = MathHelper.lerp(lerpFactor, cameraZ, headZ);

            cameraYaw = MathHelper.lerpAngleDegrees((float) lerpFactor, cameraYaw, mc.player.getYaw());
            cameraPitch = MathHelper.lerpAngleDegrees((float) lerpFactor, cameraPitch, mc.player.getPitch());

            if (distSq < 0.05) {
                isActive = false;
                isReturning = false;
                returnProgressFactor = 0.0f;
            }
            return;
        }

        if (disableOnDimensionChange.get() && mc.world.getRegistryKey() != lastDimension) {
            forceResetModule();
            return;
        }

        if (disableOnDamage.get() && mc.player.hurtTime > 0) {
            toggle();
            return;
        }

        if (disableOnPlayerDetection.get()) {
            StringBuilder sb = new StringBuilder();
            for (AbstractClientPlayerEntity player : mc.world.getPlayers()) {
                if (player == mc.player) continue;
                if (sb.length() > 0) sb.append(", ");
                sb.append(player.getName().getString());
            }

            if (sb.length() > 0) {
                String formattedMessage = customChat.get().replace("%player_name%", sb.toString());
                info(formattedMessage);
                toggle();
                return;
            }
        }

        updateCameraMovement();
    }

    private void updateCameraMovement() {
        if (isReturning || mc.currentScreen != null || mc.getWindow() == null) return;

        double baseSpeed = speed.get();
        boolean isSprinting = InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL);

        double totalSpeed = isSprinting ? baseSpeed + sprintSpeed.get() : baseSpeed;
        double moveSpeed = totalSpeed * MOVEMENT_SCALE;

        double radYaw = Math.toRadians(targetTextYaw);
        double sinYaw = Math.sin(radYaw);
        double cosYaw = Math.cos(radYaw);

        if (mc.options.forwardKey.isPressed()) {
            targetX += -sinYaw * moveSpeed;
            targetZ += cosYaw * moveSpeed;
        }
        if (mc.options.backKey.isPressed()) {
            targetX -= -sinYaw * moveSpeed;
            targetZ -= cosYaw * moveSpeed;
        }
        if (mc.options.leftKey.isPressed()) {
            targetX += cosYaw * moveSpeed;
            targetZ += sinYaw * moveSpeed;
        }
        if (mc.options.rightKey.isPressed()) {
            targetX -= cosYaw * moveSpeed;
            targetZ -= sinYaw * moveSpeed;
        }
        if (mc.options.jumpKey.isPressed()) {
            targetY += moveSpeed;
        }
        if (mc.options.sneakKey.isPressed()) {
            targetY -= moveSpeed;
        }
    }

    @EventHandler
    private void onReceivePacket(PacketEvent.Receive event) {
        if (!isActive || mc.player == null || !disableOnDamage.get()) return;

        if (event.packet instanceof EntityDamageS2CPacket packet) {
            if (packet.entityId() == mc.player.getId()) {
                warning("§7[ §cAVE§7 ]: Freecam+ disabled due to taking damage!");
                toggle();
            }
        }
    }

    // --- RENDER 3D: ESP SELF ---
    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (!isActive || mc.player == null || !espSelf.get()) return;

        Vec3d pos = new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        double w = mc.player.getWidth() / 2.0;
        double h = mc.player.getHeight();

        Box bodyBox = new Box(
            pos.x - w, pos.y, pos.z - w,
            pos.x + w, pos.y + h, pos.z + w
        );

        SettingColor color = selfEspColor.get();
        Color fillColor = new Color(color.r, color.g, color.b, ESP_FILL_ALPHA);
        Color lineColor = new Color(color.r, color.g, color.b, color.a);

        event.renderer.box(
            bodyBox.minX, bodyBox.minY, bodyBox.minZ,
            bodyBox.maxX, bodyBox.maxY, bodyBox.maxZ,
            fillColor,
            lineColor,
            ShapeMode.Both,
            0
        );
    }

    // --- RENDER 2D: TRACER SELF ---
    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (!isActive || mc.player == null || !tracerSelf.get()) return;

        Camera camera = mc.getEntityRenderDispatcher().camera;
        if (camera == null) return;

        Vec3d bodyPos = new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ());

        float screenCenterX = mc.getWindow().getScaledWidth() / 2.0f;
        float screenCenterY = mc.getWindow().getScaledHeight() / 2.0f;

        Vec3d cameraPos = (cameraX != 0.0 || cameraY != 0.0 || cameraZ != 0.0)
            ? new Vec3d(cameraX, cameraY, cameraZ)
            : mc.player.getEyePos();

        double diffX = bodyPos.x - cameraPos.x;
        double diffZ = bodyPos.z - cameraPos.z;

        double calculatedTargetYaw = Math.toDegrees(Math.atan2(diffZ, diffX)) - 90.0;

        float cameraYawVal = camera.getYaw();
        double deltaYaw = MathHelper.wrapDegrees(calculatedTargetYaw - cameraYawVal);
        double angleRad = Math.toRadians(deltaYaw - 90.0);

        float dirX = (float) Math.cos(angleRad);
        float dirY = (float) Math.sin(angleRad);

        DrawContext context = event.drawContext;
        int tracerColorHex = selfTracerColor.get().getPacked();

        drawNativeArrow(context, screenCenterX, screenCenterY, TRACER_RADIUS, dirX, dirY, -dirY, dirX, tracerColorHex);
    }

    private void drawNativeArrow(DrawContext context, float centerX, float centerY, float radius, float dirX, float dirY, float perpX, float perpY, int color) {
        float tipX = centerX + dirX * radius;
        float tipY = centerY + dirY * radius;

        float leftX = tipX - dirX * TRACER_SIZE + perpX * (TRACER_SIZE * 0.5f);
        float leftY = tipY - dirY * TRACER_SIZE + perpY * (TRACER_SIZE * 0.5f);
        float rightX = tipX - dirX * TRACER_SIZE - perpX * (TRACER_SIZE * 0.5f);
        float rightY = tipY - dirY * TRACER_SIZE - perpY * (TRACER_SIZE * 0.5f);

        drawPixelLine(context, tipX, tipY, leftX, leftY, color);
        drawPixelLine(context, tipX, tipY, rightX, rightY, color);
    }

    private void drawPixelLine(DrawContext context, float x1, float y1, float x2, float y2, int color) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float steps = Math.max(Math.abs(dx), Math.abs(dy));
        if (steps <= 0) return;

        float xInc = dx / steps;
        float yInc = dy / steps;
        float x = x1;
        float y = y1;

        for (int i = 0; i <= steps; i++) {
            context.fill((int) x, (int) y, (int) x + 1, (int) y + 1, color);
            x += xInc;
            y += yInc;
        }
    }

    @EventHandler
    private void onChunkOcclusion(ChunkOcclusionEvent event) {
        event.cancel();
    }
}
