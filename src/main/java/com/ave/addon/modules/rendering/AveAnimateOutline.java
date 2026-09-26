package com.ave.addon.modules.rendering;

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

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveAnimateOutline extends Module {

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
        .description("Completely disables Animate Outline rendering while Vanilla Freecam is active.")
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

    // Multi-Box Interpolation State
    private List<Box> currentBoxes = new ArrayList<>();
    private List<Box> targetBoxes = new ArrayList<>();
    private float alphaMultiplier = 1.0f;

    public AveAnimateOutline(Category category) {
        super(category, "ave-animate-outline", "Animates the block selection transition smoothly with multi-box VoxelShape support!");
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

        // 1. Sembunyikan jika Freecam Vanilla Meteor aktif
        if (disableInFreecam.get() && isFreecamActive()) {
            setTargetBoxes(null);
            return;
        }

        // 2. Sembunyikan jika kamera di dalam blok solid
        if (hideWhenInsideBlock.get() && isCameraInsideBlock()) {
            setTargetBoxes(null);
            return;
        }

        HitResult hit = mc.crosshairTarget;
        if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
            BlockHitResult blockHit = (BlockHitResult) hit;
            BlockPos pos = blockHit.getBlockPos();
            BlockState state = mc.world.getBlockState(pos);

            if (!state.isAir()) {
                VoxelShape shape = state.getOutlineShape(mc.world, pos);
                if (!shape.isEmpty()) {
                    List<Box> boxes = new ArrayList<>();
                    shape.forEachBox((minX, minY, minZ, maxX, maxY, maxZ) ->
                        boxes.add(new Box(minX + pos.getX(), minY + pos.getY(), minZ + pos.getZ(), maxX + pos.getX(), maxY + pos.getY(), maxZ + pos.getZ()))
                    );
                    setTargetBoxes(boxes);
                } else {
                    setTargetBoxes(List.of(new Box(pos)));
                }
            } else {
                setTargetBoxes(null);
            }
        } else {
            setTargetBoxes(null);
        }
    }

    private void setTargetBoxes(List<Box> boxes) {
        if (boxes == null || boxes.isEmpty()) {
            this.targetBoxes.clear();
            return;
        }

        this.targetBoxes = new ArrayList<>(boxes);

        if (this.currentBoxes.isEmpty()) {
            this.currentBoxes = new ArrayList<>(targetBoxes);
        }
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (disableInFreecam.get() && isFreecamActive()) return;
        if (hideWhenInsideBlock.get() && isCameraInsideBlock()) return;

        // Fade Out Smooth Transition
        if (targetBoxes.isEmpty()) {
            if (fadeOutIdle.get() && alphaMultiplier > 0.0f) {
                alphaMultiplier = Math.max(0.0f, alphaMultiplier - (float) (animSpeed.get() * 0.1));
            } else {
                alphaMultiplier = 0.0f;
                currentBoxes.clear();
                return;
            }
        } else {
            if (alphaMultiplier < 1.0f) {
                alphaMultiplier = Math.min(1.0f, alphaMultiplier + (float) (animSpeed.get() * 0.1));
            }
        }

        if (currentBoxes.isEmpty()) return;

        double factor = animSpeed.get();

        // 1. Tambahkan Box jika target memiliki lebih banyak sub-box (seperti Stairs/Fence)
        while (currentBoxes.size() < targetBoxes.size()) {
            currentBoxes.add(targetBoxes.get(currentBoxes.size()));
        }

        // 2. Safe Lerp Interpolation
        for (int i = 0; i < currentBoxes.size(); i++) {
            Box target;
            if (i < targetBoxes.size()) {
                target = targetBoxes.get(i);
            } else if (!targetBoxes.isEmpty()) {
                target = targetBoxes.get(targetBoxes.size() - 1);
            } else {
                break;
            }

            Box current = currentBoxes.get(i);
            currentBoxes.set(i, interpolateBox(current, target, factor));
        }

        // 3. Bersihkan sisa sub-box jika target sudah mengecil/kosong
        if (!targetBoxes.isEmpty() && currentBoxes.size() > targetBoxes.size()) {
            currentBoxes.subList(targetBoxes.size(), currentBoxes.size()).clear();
        }

        // Render Side & Line Colors dengan Alpha Multiplier
        SettingColor side = new SettingColor(sideColor.get().r, sideColor.get().g, sideColor.get().b, (int) (sideColor.get().a * alphaMultiplier));
        SettingColor line = new SettingColor(lineColor.get().r, lineColor.get().g, lineColor.get().b, (int) (lineColor.get().a * alphaMultiplier));

        for (Box box : currentBoxes) {
            event.renderer.box(box, side, line, shapeMode.get(), 0);
        }
    }

    private Box interpolateBox(Box from, Box to, double speed) {
        return new Box(
            from.minX + (to.minX - from.minX) * speed,
            from.minY + (to.minY - from.minY) * speed,
            from.minZ + (to.minZ - from.minZ) * speed,
            from.maxX + (to.maxX - from.maxX) * speed,
            from.maxY + (to.maxY - from.maxY) * speed,
            from.maxZ + (to.maxZ - from.maxZ) * speed
        );
    }

    private boolean isFreecamActive() {
        if (Modules.get() == null) return false;
        Freecam meteorFreecam = Modules.get().get(Freecam.class);
        return meteorFreecam != null && meteorFreecam.isActive();
    }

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
        currentBoxes.clear();
        targetBoxes.clear();
        alphaMultiplier = 0.0f;
    }
}
