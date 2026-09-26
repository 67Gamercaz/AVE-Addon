package com.ave.addon.modules.world;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.NametagUtils;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SpawnerBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import org.joml.Vector3d;

import java.util.*;

@SuppressWarnings({"unused"})
public class AveSpawnerFinder extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgFilter = settings.createGroup("Filter");
    private final SettingGroup sgTracers = settings.createGroup("Tracers");
    private final SettingGroup sgCritical = settings.createGroup("Critical Spawner");
    private final SettingGroup sgNotifications = settings.createGroup("Notifications");

    public enum TracerMode {
        Off,
        Lines,
        Arrow
    }

    public enum TracerOrigin {
        Camera,
        BottomCenter,
        Crosshair
    }

    public enum NotificationMode {
        Off,
        Toast,
        Chat,
        Both
    }

    public enum BeamMode {
        WORLD_HEIGHT,
        FIXED
    }

    public enum CriticalReason {
        NONE("Normal Spawner"),
        NATURAL_DUNGEON("Dungeon (Cobble/Mossy)"),
        BEDROCK_SURROUNDED("Bedrock Surrounded"),
        BEDROCK_BOX("Bedrock Box"),
        INVALID_BASE("Illegal/Suspicious Base");

        private final String displayName;

        CriticalReason(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public boolean isCritical() {
            return this == BEDROCK_SURROUNDED || this == BEDROCK_BOX || this == INVALID_BASE;
        }
    }

    // --- GENERAL SETTINGS ---
    private final Setting<Double> sizeText = sgGeneral.add(new DoubleSetting.Builder()
        .name("size-text")
        .description("Scale of the floating text nametag.")
        .defaultValue(2.000)
        .sliderMin(0.001)
        .sliderMax(10.000)
        .build()
    );

    private final Setting<Double> sizeHighlights = sgGeneral.add(new DoubleSetting.Builder()
        .name("size-highlights")
        .description("Thickness / Radius scale of the beacon beam highlights.")
        .defaultValue(5.000)
        .sliderMin(0.001)
        .sliderMax(10.000)
        .build()
    );

    private final Setting<Boolean> highlightsUp = sgGeneral.add(new BoolSetting.Builder()
        .name("highlights-up")
        .description("Draws a rotating beacon beam laser box from the spawner.")
        .defaultValue(true)
        .build()
    );

    private final Setting<BeamMode> beamMode = sgGeneral.add(new EnumSetting.Builder<BeamMode>()
        .name("beam-mode")
        .description("Controls how far the vertical beam extends.")
        .defaultValue(BeamMode.WORLD_HEIGHT)
        .visible(highlightsUp::get)
        .build()
    );

    private final Setting<Double> beamHeight = sgGeneral.add(new DoubleSetting.Builder()
        .name("beam-height")
        .description("Fixed beam height in blocks.")
        .defaultValue(40.0)
        .min(1.0)
        .max(384.0)
        .sliderMin(1.0)
        .sliderMax(128.0)
        .visible(() -> highlightsUp.get() && beamMode.get() == BeamMode.FIXED)
        .build()
    );

    private final Setting<Boolean> fillHighlight = sgGeneral.add(new BoolSetting.Builder()
        .name("fill-the-highlight")
        .description("Enables color fill for the spawner box and beacon beam cylinder.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> fillOpacity = sgGeneral.add(new DoubleSetting.Builder()
        .name("fill-opacity")
        .description("Opacity percentage of the fill highlight (0.001% - 100%).")
        .defaultValue(25.000)
        .min(0.001)
        .max(100.000)
        .sliderMin(0.001)
        .sliderMax(100.000)
        .build()
    );

    private final Setting<Boolean> showMobName = sgGeneral.add(new BoolSetting.Builder()
        .name("show-mob-name-spawner")
        .description("Displays floating text of the mob type inside the spawner.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showDistance = sgGeneral.add(new BoolSetting.Builder()
        .name("show-distance")
        .description("Displays the distance to the spawner below the mob name.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> tempSave = sgGeneral.add(new BoolSetting.Builder()
        .name("temporary-save-spawner-location")
        .description("Retains spawner locations in memory even if you move out of render distance.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> colorHighlights = sgGeneral.add(new ColorSetting.Builder()
        .name("color-highlights")
        .description("The color used for box outlines, fill, and beacon lines.")
        .defaultValue(new SettingColor(180, 0, 255, 255))
        .build()
    );

    private final Setting<Integer> scanInterval = sgGeneral.add(new IntSetting.Builder()
        .name("scan-interval")
        .description("How often the scanner runs, in ticks. Lower values use more CPU.")
        .defaultValue(10)
        .min(1)
        .max(100)
        .sliderMin(1)
        .sliderMax(40)
        .build()
    );

    private final Setting<Integer> scanRadius = sgGeneral.add(new IntSetting.Builder()
        .name("scan-radius")
        .description("Chunk radius around the player to scan.")
        .defaultValue(16)
        .min(1)
        .max(32)
        .sliderMin(1)
        .sliderMax(32)
        .build()
    );

    private final Setting<Integer> minY = sgGeneral.add(new IntSetting.Builder()
        .name("min-y")
        .description("Minimum Y level for spawner detection.")
        .defaultValue(-64)
        .min(-64)
        .max(319)
        .sliderMin(-64)
        .sliderMax(319)
        .build()
    );

    private final Setting<Integer> maxY = sgGeneral.add(new IntSetting.Builder()
        .name("max-y")
        .description("Maximum Y level for spawner detection.")
        .defaultValue(100)
        .min(-64)
        .max(319)
        .sliderMin(-64)
        .sliderMax(319)
        .build()
    );

    private final Setting<Double> maxDistance = sgGeneral.add(new DoubleSetting.Builder()
        .name("max-distance")
        .description("Maximum detection distance in blocks. 0 = unlimited.")
        .defaultValue(1000.0)
        .min(0.0)
        .max(10000.0)
        .sliderMin(0.0)
        .sliderMax(5000.0)
        .build()
    );

    // --- SPAWNER PICKER FILTER SETTINGS ---
    private final Setting<Set<EntityType<?>>> spawnerPicker = sgFilter.add(new EntityTypeListSetting.Builder()
        .name("spawner-picker")
        .description("Select specific spawner mob types to detect. Leave empty to detect all.")
        .defaultValue(new HashSet<>())
        .build()
    );

    private final Setting<Boolean> criticalOnly = sgFilter.add(new BoolSetting.Builder()
        .name("critical-only")
        .description("Only detect spawners classified as critical.")
        .defaultValue(false)
        .build()
    );

    // --- TRACERS SETTINGS ---
    private final Setting<TracerMode> tracerMode = sgTracers.add(new EnumSetting.Builder<TracerMode>()
        .name("tracer-mode")
        .description("How tracers are rendered pointing towards detected spawners.")
        .defaultValue(TracerMode.Lines)
        .build()
    );

    private final Setting<TracerOrigin> tracerOrigin = sgTracers.add(new EnumSetting.Builder<TracerOrigin>()
        .name("tracer-origin")
        .description("Starting point for tracer lines.")
        .defaultValue(TracerOrigin.Camera)
        .visible(() -> tracerMode.get() == TracerMode.Lines)
        .build()
    );

    private final Setting<Double> arrowSize = sgTracers.add(new DoubleSetting.Builder()
        .name("arrow-size")
        .description("Size of the screen edge indicator arrows.")
        .defaultValue(1.5)
        .sliderMin(0.5)
        .sliderMax(3.0)
        .visible(() -> tracerMode.get() == TracerMode.Arrow)
        .build()
    );

    private final Setting<Double> arrowRadius = sgTracers.add(new DoubleSetting.Builder()
        .name("arrow-radius")
        .description("Distance from crosshair for screen edge arrows.")
        .defaultValue(120.0)
        .sliderMin(50.0)
        .sliderMax(300.0)
        .visible(() -> tracerMode.get() == TracerMode.Arrow)
        .build()
    );

    // --- CRITICAL & SPAWNER PROVE SETTINGS ---
    private final Setting<Boolean> spawnerProve = sgCritical.add(new BoolSetting.Builder()
        .name("spawner-prove")
        .description("Check block directly under the spawner. If not Cobblestone or Mossy Cobblestone, mark as special/yellow.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> criticalCheck = sgCritical.add(new BoolSetting.Builder()
        .name("critical-spawner-check")
        .description("Highlights spawners in yellow/custom color if surrounded by bedrock.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> insideBedrockBox = sgCritical.add(new BoolSetting.Builder()
        .name("inside-bedrock-box")
        .description("Marks spawner as critical if enclosed inside a bedrock room/hole.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> criticalColor = sgCritical.add(new ColorSetting.Builder()
        .name("critical-spawner-color")
        .description("Color used for special/critical spawners.")
        .defaultValue(new SettingColor(255, 255, 0, 255))
        .visible(() -> criticalCheck.get() || spawnerProve.get() || insideBedrockBox.get())
        .build()
    );

    // --- NOTIFICATION SETTINGS ---
    private final Setting<NotificationMode> notificationMode = sgNotifications.add(new EnumSetting.Builder<NotificationMode>()
        .name("notification-mode")
        .description("Display alerts when a new spawner is detected.")
        .defaultValue(NotificationMode.Both)
        .build()
    );

    private final Setting<Integer> toastLimit = sgNotifications.add(new IntSetting.Builder()
        .name("toast-limit")
        .description("Max toast alerts per tick update.")
        .defaultValue(1)
        .min(1)
        .max(5)
        .visible(() -> notificationMode.get() == NotificationMode.Toast || notificationMode.get() == NotificationMode.Both)
        .build()
    );

    private final Setting<Integer> chatLimit = sgNotifications.add(new IntSetting.Builder()
        .name("chat-limit")
        .description("Max chat messages per tick update.")
        .defaultValue(3)
        .min(1)
        .max(10)
        .visible(() -> notificationMode.get() == NotificationMode.Chat || notificationMode.get() == NotificationMode.Both)
        .build()
    );

    public record SpawnerData(
        String mobName,
        EntityType<?> entityType,
        CriticalReason criticalReason,
        long timestamp
    ) {
        public boolean isCritical() {
            return criticalReason.isCritical();
        }
    }

    private final Map<BlockPos, SpawnerData> spawners = new HashMap<>();
    private final Set<BlockPos> notifiedSpawners = new HashSet<>();
    private int scanTimer;

    public AveSpawnerFinder(Category category) {
        super(category, "ave-spawner-finder", "Highlights nearby mob spawners with advanced tracking features.");
    }

    @Override
    public void onDeactivate() {
        spawners.clear();
        notifiedSpawners.clear();
        scanTimer = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null) return;

        if (++scanTimer < scanInterval.get()) return;
        scanTimer = 0;

        List<BlockPos> newlyFound = new ArrayList<>();

        double playerX = mc.player.getX();
        double playerY = mc.player.getY();
        double playerZ = mc.player.getZ();
        double maxDist = maxDistance.get();
        double maxDistSq = maxDist * maxDist;

        // Cleanup
        spawners.entrySet().removeIf(entry -> {
            BlockPos pos = entry.getKey();

            if (maxDist > 0) {
                double dx = pos.getX() + 0.5 - playerX;
                double dy = pos.getY() + 0.5 - playerY;
                double dz = pos.getZ() + 0.5 - playerZ;
                if (dx * dx + dy * dy + dz * dz > maxDistSq) return true;
            }

            if (mc.world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
                return !(mc.world.getBlockState(pos).getBlock() instanceof SpawnerBlock);
            }

            return false;
        });

        notifiedSpawners.removeIf(pos -> !spawners.containsKey(pos));

        int playerChunkX = ((int) Math.floor(playerX)) >> 4;
        int playerChunkZ = ((int) Math.floor(playerZ)) >> 4;
        int radius = scanRadius.get();

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int chunkX = playerChunkX + x;
                int chunkZ = playerChunkZ + z;

                if (!mc.world.isChunkLoaded(chunkX, chunkZ)) continue;

                WorldChunk chunk = mc.world.getChunkManager().getWorldChunk(chunkX, chunkZ);
                if (chunk == null) continue;

                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (!(blockEntity instanceof MobSpawnerBlockEntity spawner)) continue;

                    BlockPos pos = blockEntity.getPos();

                    if (pos.getY() < minY.get() || pos.getY() > maxY.get()) continue;

                    if (maxDist > 0) {
                        double dx = pos.getX() + 0.5 - playerX;
                        double dy = pos.getY() + 0.5 - playerY;
                        double dz = pos.getZ() + 0.5 - playerZ;
                        if (dx * dx + dy * dy + dz * dz > maxDistSq) continue;
                    }

                    String currentMobName = "Mob Spawner";
                    EntityType<?> foundType = null;

                    if (spawner.getLogic() != null) {
                        Entity renderedEntity = spawner.getLogic().getRenderedEntity(mc.world, pos);
                        if (renderedEntity != null) {
                            foundType = renderedEntity.getType();
                            if (foundType != null) {
                                currentMobName = foundType.getName().getString();
                            }
                        }
                    }

                    Set<EntityType<?>> picker = spawnerPicker.get();
                    if (picker != null && !picker.isEmpty() && foundType != null && !picker.contains(foundType)) {
                        spawners.remove(pos);
                        notifiedSpawners.remove(pos);
                        continue;
                    }

                    CriticalReason reason = validateSpawnerEnvironment(mc.world, pos);

                    if (criticalOnly.get() && !reason.isCritical()) {
                        spawners.remove(pos);
                        notifiedSpawners.remove(pos);
                        continue;
                    }

                    spawners.put(pos, new SpawnerData(
                        currentMobName,
                        foundType,
                        reason,
                        System.currentTimeMillis()
                    ));

                    if (notifiedSpawners.add(pos)) {
                        newlyFound.add(pos);
                    }
                }
            }
        }

        if (!newlyFound.isEmpty()) {
            sendNotifications(newlyFound);
        }
    }

    private CriticalReason validateSpawnerEnvironment(World world, BlockPos pos) {
        if (insideBedrockBox.get() && checkIsBedrockBox(world, pos)) {
            return CriticalReason.BEDROCK_BOX;
        }

        if (criticalCheck.get() && checkIsBedrockSurrounded(world, pos)) {
            return CriticalReason.BEDROCK_SURROUNDED;
        }

        if (spawnerProve.get()) {
            BlockPos belowPos = pos.down();
            BlockState belowState = world.getBlockState(belowPos);
            boolean isNaturalFloor = belowState.isOf(Blocks.COBBLESTONE) || belowState.isOf(Blocks.MOSSY_COBBLESTONE);

            if (isNaturalFloor) {
                return CriticalReason.NATURAL_DUNGEON;
            } else {
                return CriticalReason.INVALID_BASE;
            }
        }

        return CriticalReason.NONE;
    }

    private boolean checkIsBedrockSurrounded(World world, BlockPos pos) {
        int bedrockCount = 0;
        for (Direction dir : Direction.values()) {
            if (world.getBlockState(pos.offset(dir)).isOf(Blocks.BEDROCK)) {
                bedrockCount++;
            }
        }
        return bedrockCount >= 3;
    }

    private boolean checkIsBedrockBox(World world, BlockPos pos) {
        int bedrockCount = 0;
        for (int x = -2; x <= 2; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -2; z <= 2; z++) {
                    if (world.getBlockState(pos.add(x, y, z)).isOf(Blocks.BEDROCK)) {
                        bedrockCount++;
                    }
                }
            }
        }
        return bedrockCount >= 10;
    }

    private void sendNotifications(List<BlockPos> positions) {
        NotificationMode mode = notificationMode.get();
        if (mode == NotificationMode.Off) return;

        boolean allowToast = mode == NotificationMode.Toast || mode == NotificationMode.Both;
        boolean allowChat = mode == NotificationMode.Chat || mode == NotificationMode.Both;

        int toastSent = 0;
        int chatSent = 0;

        for (BlockPos pos : positions) {
            SpawnerData data = spawners.get(pos);
            if (data == null) continue;

            String alertTitle = data.isCritical() ? "SPECIAL/CRITICAL SPAWNER!" : "Spawner Found!";
            String alertBody = String.format("%s at [%d, %d, %d] - %s", data.mobName(), pos.getX(), pos.getY(), pos.getZ(), data.criticalReason().getDisplayName());

            if (allowToast && toastSent < toastLimit.get()) {
                SystemToast.show(
                    mc.getToastManager(),
                    SystemToast.Type.LOW_DISK_SPACE,
                    Text.literal(alertTitle),
                    Text.literal(alertBody)
                );
                toastSent++;
            }

            if (allowChat && chatSent < chatLimit.get()) {
                Formatting color = data.isCritical() ? Formatting.YELLOW : Formatting.LIGHT_PURPLE;
                Text msg = Text.literal(" ")
                    .append(Text.literal("[").formatted(Formatting.DARK_GRAY))
                    .append(Text.literal("AVE").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD))
                    .append(Text.literal("] ").formatted(Formatting.DARK_GRAY))
                    .append(Text.literal(data.mobName()).formatted(Formatting.WHITE, Formatting.BOLD))
                    .append(Text.literal(" spawner found at ").formatted(Formatting.GRAY))
                    .append(Text.literal(String.format("[%d, %d, %d]", pos.getX(), pos.getY(), pos.getZ())).formatted(color, Formatting.BOLD));

                mc.player.sendMessage(msg, false);
                chatSent++;
            }
        }

        if (toastSent > 0 || chatSent > 0) {
            mc.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0F, 1.0F);
        }
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (mc.world == null || mc.player == null || spawners.isEmpty()) return;

        for (Map.Entry<BlockPos, SpawnerData> entry : spawners.entrySet()) {
            BlockPos pos = entry.getKey();
            SpawnerData data = entry.getValue();

            if (!tempSave.get() && !mc.world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) continue;

            SettingColor baseColor = data.isCritical() ? criticalColor.get() : colorHighlights.get();
            Color outlineColor = new Color(baseColor.r, baseColor.g, baseColor.b, baseColor.a);

            int alpha = (int) Math.min(255, Math.max(0, Math.round((fillOpacity.get() / 100.0) * 255)));
            Color fillColor = new Color(baseColor.r, baseColor.g, baseColor.b, alpha);

            ShapeMode shapeMode = fillHighlight.get() ? ShapeMode.Both : ShapeMode.Lines;

            // 1. RENDER SPAWNER BOX
            event.renderer.box(
                pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1,
                fillColor,
                outlineColor,
                shapeMode,
                0
            );

            // 2. RENDER ROTATING BEACON BEAM (Balok Memutar 360 Deg)
            if (highlightsUp.get()) {
                double centerX = pos.getX() + 0.5;
                double centerZ = pos.getZ() + 0.5;
                double startY = pos.getY() + 1.0;
                double endY = beamMode.get() == BeamMode.FIXED
                    ? Math.min(mc.world.getHeight(), startY + beamHeight.get())
                    : mc.world.getHeight();

                double beamScale = 0.05 * sizeHighlights.get();

                double angle = (System.currentTimeMillis() % 36000L) / 36000.0 * (2 * Math.PI);
                double cos = Math.cos(angle) * beamScale;
                double sin = Math.sin(angle) * beamScale;

                double x1 = centerX + (-cos - -sin);
                double z1 = centerZ + (-sin + -cos);

                double x2 = centerX + (cos - -sin);
                double z2 = centerZ + (sin + -cos);

                double x3 = centerX + (cos - sin);
                double z3 = centerZ + (sin + cos);

                double x4 = centerX + (-cos - sin);
                double z4 = centerZ + (-sin + cos);

                if (fillHighlight.get() && alpha > 0) {
                    event.renderer.quad(x1, startY, z1, x2, startY, z2, x2, endY, z2, x1, endY, z1, fillColor);
                    event.renderer.quad(x2, startY, z2, x3, startY, z3, x3, endY, z3, x2, endY, z2, fillColor);
                    event.renderer.quad(x3, startY, z3, x4, startY, z4, x4, endY, z4, x3, endY, z3, fillColor);
                    event.renderer.quad(x4, startY, z4, x1, startY, z1, x1, endY, z1, x4, endY, z4, fillColor);
                }

                event.renderer.line(x1, startY, z1, x2, startY, z2, outlineColor);
                event.renderer.line(x2, startY, z2, x3, startY, z3, outlineColor);
                event.renderer.line(x3, startY, z3, x4, startY, z4, outlineColor);
                event.renderer.line(x4, startY, z4, x1, startY, z1, outlineColor);

                event.renderer.line(x1, endY, z1, x2, endY, z2, outlineColor);
                event.renderer.line(x2, endY, z2, x3, endY, z3, outlineColor);
                event.renderer.line(x3, endY, z3, x4, endY, z4, outlineColor);
                event.renderer.line(x4, endY, z4, x1, endY, z1, outlineColor);

                event.renderer.line(x1, startY, z1, x1, endY, z1, outlineColor);
                event.renderer.line(x2, startY, z2, x2, endY, z2, outlineColor);
                event.renderer.line(x3, startY, z3, x3, endY, z3, outlineColor);
                event.renderer.line(x4, startY, z4, x4, endY, z4, outlineColor);
            }

            // 3. RENDER TRACER LINES
            if (tracerMode.get() == TracerMode.Lines) {
                Vec3d start = getTracerStartPos();

                event.renderer.line(
                    start.x, start.y, start.z,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    outlineColor
                );
            }
        }
    }

    private Vec3d getTracerStartPos() {
        return switch (tracerOrigin.get()) {
            case Crosshair -> RenderUtils.center.add(mc.player.getRotationVec(1.0F).multiply(0.5));
            case BottomCenter -> new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ());
            case Camera -> RenderUtils.center;
        };
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.world == null || mc.player == null || spawners.isEmpty()) return;

        double screenWidth = mc.getWindow().getScaledWidth();
        double screenHeight = mc.getWindow().getScaledHeight();

        for (Map.Entry<BlockPos, SpawnerData> entry : spawners.entrySet()) {
            BlockPos pos = entry.getKey();
            SpawnerData data = entry.getValue();

            if (!tempSave.get() && !mc.world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) continue;

            SettingColor color = data.isCritical() ? criticalColor.get() : colorHighlights.get();

            double distanceSq = mc.player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            double distance = Math.sqrt(distanceSq);
            String distanceText = formatDistance(distance);

            Vector3d textWorldPos = new Vector3d(pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5);

            if (NametagUtils.to2D(textWorldPos, sizeText.get())) {
                NametagUtils.begin(textWorldPos);

                double textX = 0;
                double textY = 0;

                if (showMobName.get()) {
                    double nameWidth = TextRenderer.get().getWidth(data.mobName());
                    TextRenderer.get().render(data.mobName(), textX - (nameWidth / 2.0), textY, color, true);
                    textY += TextRenderer.get().getHeight() + 2;
                }

                if (data.isCritical()) {
                    String reasonText = data.criticalReason().getDisplayName();
                    double reasonWidth = TextRenderer.get().getWidth(reasonText);
                    TextRenderer.get().render(reasonText, textX - (reasonWidth / 2.0), textY, color, true);
                    textY += TextRenderer.get().getHeight() + 2;
                }

                if (showDistance.get()) {
                    double distWidth = TextRenderer.get().getWidth(distanceText);
                    TextRenderer.get().render(distanceText, textX - (distWidth / 2.0), textY, new Color(230, 230, 230), true);
                }

                NametagUtils.end();
            }

            if (tracerMode.get() == TracerMode.Arrow) {
                Vector3d targetPos = new Vector3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);

                boolean projected = NametagUtils.to2D(targetPos, 1.0);
                if (!projected || isOffscreen(targetPos, screenWidth, screenHeight)) {
                    renderOffscreenArrow(pos, color, screenWidth, screenHeight, projected);
                }
            }
        }
    }

    private boolean isOffscreen(Vector3d screenPos, double width, double height) {
        return screenPos.x < 0 || screenPos.x > width || screenPos.y < 0 || screenPos.y > height;
    }

    private void renderOffscreenArrow(BlockPos pos, Color color, double width, double height, boolean wasProjected) {
        double centerX = width / 2.0;
        double centerY = height / 2.0;

        Vec3d cameraPos = RenderUtils.center;
        Vec3d targetWorldPos = new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        Vec3d lookVec = mc.player.getRotationVec(1.0F);
        Vec3d toTarget = targetWorldPos.subtract(cameraPos).normalize();

        boolean isBehind = lookVec.dotProduct(toTarget) < 0;

        double deltaX;
        double deltaY;

        if (isBehind) {
            deltaX = -(targetWorldPos.x - cameraPos.x);
            deltaY = -(targetWorldPos.z - cameraPos.z);
        } else {
            Vector3d screenPos = new Vector3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            if (wasProjected) {
                deltaX = screenPos.x - centerX;
                deltaY = screenPos.y - centerY;
            } else {
                deltaX = targetWorldPos.x - cameraPos.x;
                deltaY = targetWorldPos.z - cameraPos.z;
            }
        }

        double angle = Math.atan2(deltaY, deltaX);
        double radius = arrowRadius.get();

        double arrowCenterX = centerX + radius * Math.cos(angle);
        double arrowCenterY = centerY + radius * Math.sin(angle);

        double size = 6.0 * arrowSize.get();

        TextRenderer.get().render("➤", arrowCenterX - size, arrowCenterY - size, color, true);
    }

    private String formatDistance(double meters) {
        if (meters >= 1000) {
            double km = meters / 1000.0;
            if (km >= 10) {
                return String.format("%.0fkm", km);
            } else {
                return String.format("%.1fkm", km).replace(",", ".");
            }
        }
        return String.format("%.0fm", meters);
    }
}
