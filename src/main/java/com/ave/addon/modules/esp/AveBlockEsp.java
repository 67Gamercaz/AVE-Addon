package com.ave.addon.modules.esp;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

import java.util.*;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveBlockEsp extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.createGroup("ESP Box Settings");
    private final SettingGroup sgTracers = settings.createGroup("Center Tracers Settings");
    private final SettingGroup sgCustom = settings.createGroup("Custom Colors (Text Config)");

    public enum EspMode {
        Full,
        Half
    }

    // --- GENERAL SETTINGS ---
    private final Setting<Integer> range = sgGeneral.add(new IntSetting.Builder()
        .name("range")
        .description("Scan range around player.")
        .defaultValue(32)
        .range(8, 128)
        .sliderRange(8, 64)
        .build()
    );

    private final Setting<List<Block>> blocks = sgGeneral.add(new BlockListSetting.Builder()
        .name("target-blocks")
        .description("Target blocks to display ESP and Tracers.")
        .defaultValue(Blocks.ANCIENT_DEBRIS, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE)
        .build()
    );

    // --- ANTI-XRAY / PERSISTENT CACHE SETTINGS ---
    private final Setting<Boolean> ignoreIfBlockChange = sgGeneral.add(new BoolSetting.Builder()
        .name("ignore-if-block-change")
        .description("Keep rendering ESP/Tracers even if server changes/hides the block (Anti-Xray bypass).")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> unloadIfChunkUnload = sgGeneral.add(new BoolSetting.Builder()
        .name("unload-if-on-chunk-unload")
        .description("Clear cached blocks when their chunk unloads.")
        .defaultValue(true)
        .visible(ignoreIfBlockChange::get)
        .build()
    );

    // --- RENDER BOX SETTINGS ---
    private final Setting<Boolean> renderBox = sgRender.add(new BoolSetting.Builder()
        .name("render-box")
        .description("Render ESP box around targeted blocks.")
        .defaultValue(true)
        .build()
    );

    private final Setting<EspMode> espMode = sgRender.add(new EnumSetting.Builder<EspMode>()
        .name("esp-mode")
        .description("ESP box size mode (Full block or Half scaled).")
        .defaultValue(EspMode.Full)
        .visible(renderBox::get)
        .build()
    );

    private final Setting<Double> halfScale = sgRender.add(new DoubleSetting.Builder()
        .name("half-scale")
        .description("Scale factor for Half mode.")
        .defaultValue(0.5)
        .min(0.1)
        .max(0.9)
        .sliderMin(0.1)
        .sliderMax(0.9)
        .visible(() -> renderBox.get() && espMode.get() == EspMode.Half)
        .build()
    );

    private final Setting<Boolean> voxelShape = sgRender.add(new BoolSetting.Builder()
        .name("voxel-shape")
        .description("Follow the exact voxel block shape.")
        .defaultValue(true)
        .visible(renderBox::get)
        .build()
    );

    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("Box render style.")
        .defaultValue(ShapeMode.Both)
        .visible(renderBox::get)
        .build()
    );

    private final Setting<SettingColor> defaultBoxColor = sgRender.add(new ColorSetting.Builder()
        .name("default-box-color")
        .description("Default color for ESP box.")
        .defaultValue(new SettingColor(0, 255, 255, 120))
        .visible(renderBox::get)
        .build()
    );

    // --- CENTER TRACERS SETTINGS ---
    private final Setting<Boolean> tracers = sgTracers.add(new BoolSetting.Builder()
        .name("enable-tracers")
        .description("Render tracer lines from the center of screen.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> defaultTracerColor = sgTracers.add(new ColorSetting.Builder()
        .name("default-tracer-color")
        .description("Default color for tracer lines.")
        .defaultValue(new SettingColor(0, 255, 255, 200))
        .visible(tracers::get)
        .build()
    );

    private final Setting<Double> maxTracerDist = sgTracers.add(new DoubleSetting.Builder()
        .name("max-tracer-distance")
        .description("Max distance to draw tracer lines.")
        .defaultValue(64.0)
        .sliderRange(8.0, 128.0)
        .visible(tracers::get)
        .build()
    );

    // --- CUSTOM TEXT CONFIGURATIONS ---
    private final Setting<List<String>> customBoxColorsText = sgCustom.add(new StringListSetting.Builder()
        .name("custom-box-colors")
        .description("Format: block:r,g,b or block:#HEX (e.g. minecraft:ancient_debris:255,100,0)")
        .defaultValue(List.of(
            "minecraft:ancient_debris:255,100,0",
            "minecraft:diamond_ore:#00C8FF",
            "minecraft:deepslate_diamond_ore:#00C8FF"
        ))
        .build()
    );

    private final Setting<List<String>> customTracerColorsText = sgCustom.add(new StringListSetting.Builder()
        .name("custom-tracer-colors")
        .description("Format: block:r,g,b or block:#HEX for custom tracers.")
        .defaultValue(List.of(
            "minecraft:ancient_debris:255,100,0",
            "minecraft:diamond_ore:#00C8FF",
            "minecraft:deepslate_diamond_ore:#00C8FF"
        ))
        .build()
    );

    // Menyimpan posisi tetap beserta jenis block-nya untuk fitur Anti-Xray / Persistent Cache
    private static final int SCAN_BUDGET_PER_TICK = 8192;
    private final Map<BlockPos, Block> persistentBlocks = new HashMap<>();
    private final List<BlockPos> foundBlocks = new ArrayList<>();
    private final Set<BlockPos> scanResults = new LinkedHashSet<>();
    private BlockPos scanOrigin;
    private int scanRange;
    private int scanIndex;

    public AveBlockEsp(Category category) {
        super(category, "ave-block-esp", "Custom block ESP with Anti-Xray persistent cache & center tracers by AVE.");
    }

    @Override
    public void onActivate() {
        if (!ignoreIfBlockChange.get()) {
            persistentBlocks.clear();
        }
        foundBlocks.clear();
        resetScan();
    }

    @Override
    public void onDeactivate() {
        // Jika modul dimatikan total, bersihkan cache total
        persistentBlocks.clear();
        foundBlocks.clear();
        resetScan();
    }

    private void resetScan() {
        scanOrigin = null;
        scanIndex = 0;
        scanResults.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null) return;

        // Cek chunk unloading jika opsi aktif
        List<Block> targets = blocks.get();
        if (!ignoreIfBlockChange.get()) persistentBlocks.clear();
        else persistentBlocks.entrySet().removeIf(entry -> !targets.contains(entry.getValue())
            || (unloadIfChunkUnload.get()
                && !mc.world.isChunkLoaded(entry.getKey().getX() >> 4, entry.getKey().getZ() >> 4)));

        BlockPos playerPos = mc.player.getBlockPos();
        int r = range.get();
        if (scanOrigin == null || scanRange != r
            || Math.abs(scanOrigin.getX() - playerPos.getX()) > 8
            || Math.abs(scanOrigin.getY() - playerPos.getY()) > 8
            || Math.abs(scanOrigin.getZ() - playerPos.getZ()) > 8) {
            scanOrigin = playerPos.toImmutable();
            scanRange = r;
            scanIndex = 0;
            scanResults.clear();
        }
        int side = scanRange * 2 + 1;
        int total = side * side * side;
        int end = Math.min(total, scanIndex + SCAN_BUDGET_PER_TICK);
        for (; scanIndex < end; scanIndex++) {
            int x = scanIndex / (side * side) - scanRange;
            int y = (scanIndex / side) % side - scanRange;
            int z = scanIndex % side - scanRange;
            BlockPos pos = scanOrigin.add(x, y, z);
            Block block = mc.world.getBlockState(pos).getBlock();
            if (targets.contains(block)) {
                BlockPos immutable = pos.toImmutable();
                scanResults.add(immutable);
                if (ignoreIfBlockChange.get()) persistentBlocks.put(immutable, block);
            }
        }

        if (scanIndex >= total) {
            foundBlocks.clear();
            foundBlocks.addAll(scanResults);
            if (ignoreIfBlockChange.get()) {
                for (BlockPos pos : persistentBlocks.keySet()) {
                    if (Math.abs(pos.getX() - scanOrigin.getX()) <= r
                        && Math.abs(pos.getY() - scanOrigin.getY()) <= r
                        && Math.abs(pos.getZ() - scanOrigin.getZ()) <= r
                        && !scanResults.contains(pos)) foundBlocks.add(pos);
                }
            }
            resetScan();
        }
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (mc.player == null || mc.world == null) return;

        Vec3d eyes = RenderUtils.center;
        double maxDistSq = maxTracerDist.get() * maxTracerDist.get();
        List<Block> targets = blocks.get();

        for (BlockPos pos : foundBlocks) {
            BlockState state = mc.world.getBlockState(pos);
            Block block = state.getBlock();
            Block cachedBlock = ignoreIfBlockChange.get() ? persistentBlocks.get(pos) : null;
            if (cachedBlock == null && !targets.contains(block)) continue;
            if (cachedBlock != null && block != cachedBlock) {
                block = cachedBlock;
                state = block.getDefaultState();
            }

            SettingColor boxColor = parseColorFromText(block, customBoxColorsText.get(), defaultBoxColor.get());
            SettingColor tracerColor = parseColorFromText(block, customTracerColorsText.get(), defaultTracerColor.get());

            // Render ESP Box
            if (renderBox.get()) {
                Box box;
                if (voxelShape.get()) {
                    VoxelShape shape = state.getOutlineShape(mc.world, pos);
                    box = shape.isEmpty() ? new Box(pos) : shape.getBoundingBox().offset(pos);
                } else {
                    box = new Box(pos);
                }

                if (espMode.get() == EspMode.Half) {
                    double s = halfScale.get();
                    double cx = pos.getX() + 0.5;
                    double cy = pos.getY() + 0.5;
                    double cz = pos.getZ() + 0.5;

                    box = new Box(
                        cx - (box.getLengthX() * s / 2.0),
                        cy - (box.getLengthY() * s / 2.0),
                        cz - (box.getLengthZ() * s / 2.0),
                        cx + (box.getLengthX() * s / 2.0),
                        cy + (box.getLengthY() * s / 2.0),
                        cz + (box.getLengthZ() * s / 2.0)
                    );
                }

                event.renderer.box(box, boxColor, boxColor, shapeMode.get(), 0);
            }

            // Render Center Screen Tracer
            if (tracers.get()) {
                double distSq = mc.player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                if (distSq <= maxDistSq) {
                    event.renderer.line(
                        eyes.x, eyes.y, eyes.z,
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        tracerColor
                    );
                }
            }
        }
    }

    private SettingColor parseColorFromText(Block block, List<String> configList, SettingColor defaultColor) {
        Identifier blockId = Registries.BLOCK.getId(block);
        String blockStr = blockId.toString();
        String simpleName = blockId.getPath();

        for (String entry : configList) {
            try {
                int lastColon = entry.lastIndexOf(':');
                if (lastColon == -1) continue;

                String targetBlock = entry.substring(0, lastColon).trim();
                String colorStr = entry.substring(lastColon + 1).trim();

                if (blockStr.equalsIgnoreCase(targetBlock) || simpleName.equalsIgnoreCase(targetBlock)) {
                    return parseColorString(colorStr, defaultColor);
                }
            } catch (Exception ignored) {}
        }

        return defaultColor;
    }

    private SettingColor parseColorString(String colorStr, SettingColor fallback) {
        try {
            if (colorStr.startsWith("#")) {
                String hex = colorStr.substring(1);
                int r = Integer.parseInt(hex.substring(0, 2), 16);
                int g = Integer.parseInt(hex.substring(2, 4), 16);
                int b = Integer.parseInt(hex.substring(4, 6), 16);
                int a = hex.length() >= 8 ? Integer.parseInt(hex.substring(6, 8), 16) : fallback.a;
                return new SettingColor(r, g, b, a);
            }

            String[] parts = colorStr.split(",");
            if (parts.length >= 3) {
                int r = Integer.parseInt(parts[0].trim());
                int g = Integer.parseInt(parts[1].trim());
                int b = Integer.parseInt(parts.length >= 3 ? parts[2].trim() : "0");
                int a = parts.length >= 4 ? Integer.parseInt(parts[3].trim()) : fallback.a;
                return new SettingColor(r, g, b, a);
            }
        } catch (Exception ignored) {}

        return fallback;
    }
}
