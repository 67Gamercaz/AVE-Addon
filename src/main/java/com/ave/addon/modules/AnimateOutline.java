package com.ave.addon.modules;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.Freecam;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.BlockState;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AnimateOutline extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgAnimation = settings.createGroup("Animation");

    // --- GENERAL SETTINGS ---

    public final Setting<Boolean> advanced = sgGeneral.add(new BoolSetting.Builder()
        .name("advanced")
        .description("Shows advanced block outline properties.")
        .defaultValue(true)
        .build()
    );

    public final Setting<ShapeMode> shapeMode = sgGeneral.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("How the shape is rendered (Both, Lines, Sides).")
        .defaultValue(ShapeMode.Both)
        .build()
    );

    public final Setting<SettingColor> sideColor = sgGeneral.add(new ColorSetting.Builder()
        .name("side-color")
        .description("Color of the side fills.")
        .defaultValue(new SettingColor(0, 0, 0, 50))
        .build()
    );

    public final Setting<SettingColor> lineColor = sgGeneral.add(new ColorSetting.Builder()
        .name("line-color")
        .description("Color of the outline lines.")
        .defaultValue(new SettingColor(255, 255, 255, 255))
        .build()
    );

    public final Setting<Boolean> hideWhenInsideBlock = sgGeneral.add(new BoolSetting.Builder()
        .name("hide-when-inside-block")
        .description("Hides the selection overlay when the camera/eyes are inside a solid block.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> disableInFreecam = sgGeneral.add(new BoolSetting.Builder()
        .name("disable-in-freecam")
        .description("Completely disables Animate Outline rendering while Freecam is active.")
        .defaultValue(true)
        .build()
    );

    // --- ANIMATION SETTINGS ---

    public final Setting<Double> animSpeed = sgAnimation.add(new DoubleSetting.Builder()
        .name("animation-speed")
        .description("Speed transition interpolation factor.")
        .defaultValue(0.3)
        .min(0.05)
        .max(1.0)
        .sliderMin(0.05)
        .sliderMax(1.0)
        .build()
    );

    public final Setting<Boolean> fadeOutIdle = sgAnimation.add(new BoolSetting.Builder()
        .name("fade-out-idle")
        .description("Fades out outline smoothly when looking at air.")
        .defaultValue(true)
        .build()
    );

    // Render Interpolation State
    private Vec3d currentMin = null;
    private Vec3d currentMax = null;
    private Vec3d targetMin = null;
    private Vec3d targetMax = null;
    private float alphaMultiplier = 1.0f;

    public AnimateOutline(Category category) {
        super(category, "animate-outline", "Animates the block selection transition smoothly with Freecam & inside-block protection!");
    }

    @Override
    public void onActivate() {
        resetState();
    }

    @Override
    public void onDeactivate() {
        resetState();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;

        // 1. Sembunyikan total jika Freecam (Meteor / FreecamPlus) sedang aktif
        if (disableInFreecam.get() && isFreecamActive()) {
            setTarget(null);
            return;
        }

        // 2. Sembunyikan jika kamera tenggelam di dalam blok solid
        if (hideWhenInsideBlock.get() && isCameraInsideBlock()) {
            setTarget(null);
            return;
        }

        HitResult hit = mc.crosshairTarget;
        if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
            BlockHitResult blockHit = (BlockHitResult) hit;
            BlockPos pos = blockHit.getBlockPos();
            BlockState state = mc.world.getBlockState(pos);

            if (!state.isAir()) {
                VoxelShape shape = state.getOutlineShape(mc.world, pos);
                Box box = shape.isEmpty() ? new Box(pos) : shape.getBoundingBox().offset(pos);
                setTarget(box);
            } else {
                setTarget(null);
            }
        } else {
            setTarget(null);
        }
    }

    private void setTarget(Box targetBox) {
        if (targetBox == null) {
            targetMin = null;
            targetMax = null;
            return;
        }

        this.targetMin = new Vec3d(targetBox.minX, targetBox.minY, targetBox.minZ);
        this.targetMax = new Vec3d(targetBox.maxX, targetBox.maxY, targetBox.maxZ);

        if (currentMin == null || currentMax == null) {
            currentMin = targetMin;
            currentMax = targetMax;
        }
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (disableInFreecam.get() && isFreecamActive()) return;
        if (hideWhenInsideBlock.get() && isCameraInsideBlock()) return;

        // Fade Out Smooth Transition
        if (targetMin == null || targetMax == null) {
            if (fadeOutIdle.get() && alphaMultiplier > 0.0f) {
                alphaMultiplier = Math.max(0.0f, alphaMultiplier - (float) (animSpeed.get() * 0.1));
            } else {
                alphaMultiplier = 0.0f;
                return;
            }
        } else {
            if (alphaMultiplier < 1.0f) {
                alphaMultiplier = Math.min(1.0f, alphaMultiplier + (float) (animSpeed.get() * 0.1));
            }
        }

        if (currentMin == null || currentMax == null) return;

        // Posisi Interpolasi Animasi (Smooth Lerp)
        double factor = animSpeed.get();
        if (targetMin != null && targetMax != null) {
            currentMin = interpolateVec(currentMin, targetMin, factor);
            currentMax = interpolateVec(currentMax, targetMax, factor);
        }

        Box renderBox = new Box(currentMin.x, currentMin.y, currentMin.z, currentMax.x, currentMax.y, currentMax.z);

        // Aplikasi Alpha Multiplier ke Side & Line Colors
        SettingColor side = new SettingColor(sideColor.get().r, sideColor.get().g, sideColor.get().b, (int) (sideColor.get().a * alphaMultiplier));
        SettingColor line = new SettingColor(lineColor.get().r, lineColor.get().g, lineColor.get().b, (int) (lineColor.get().a * alphaMultiplier));

        event.renderer.box(renderBox, side, line, shapeMode.get(), 0);
    }

    private Vec3d interpolateVec(Vec3d from, Vec3d to, double speed) {
        return new Vec3d(
            from.x + (to.x - from.x) * speed,
            from.y + (to.y - from.y) * speed,
            from.z + (to.z - from.z) * speed
        );
    }
    
    /**
     * Pengecekan apakah modul Freecam Bawaan Meteor Client sedang aktif.
     * (FreecamPlus milik AVE Addon dikecualikan agar Animate Outline tetap muncul).
     */
    private boolean isFreecamActive() {
        if (Modules.get() == null) return false;

        // Hanya mengecek Freecam Bawaan Meteor Client
        Freecam meteorFreecam = Modules.get().get(Freecam.class);
        return meteorFreecam != null && meteorFreecam.isActive();
    }

    /**
     * Pengecekan akurat apakah kamera / mata aktif pemain sedang tenggelam di dalam Hitbox VoxelShape blok solid.
     */
    private boolean isCameraInsideBlock() {
        if (mc.gameRenderer == null || mc.world == null) return false;

        Vec3d camPos = mc.gameRenderer.getCamera().getCameraPos();
        BlockPos pos = BlockPos.ofFloored(camPos);
        BlockState state = mc.world.getBlockState(pos);

        if (state.isAir()) return false;

        VoxelShape shape = state.getCollisionShape(mc.world, pos);
        if (shape.isEmpty()) return false;

        return shape.getBoundingBox().offset(pos).contains(camPos);
    }

    private void resetState() {
        currentMin = null;
        currentMax = null;
        targetMin = null;
        targetMax = null;
        alphaMultiplier = 0.0f;
    }
}
