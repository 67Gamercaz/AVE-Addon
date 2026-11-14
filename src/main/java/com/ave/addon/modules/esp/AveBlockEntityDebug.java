package com.ave.addon.modules.esp;

import com.ave.addon.modules.camera.AveFreecam;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.Freecam;
import meteordevelopment.meteorclient.utils.render.NametagUtils;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;
import org.joml.Vector3d;

import java.util.*;

@SuppressWarnings({"unused"})
public class AveBlockEntityDebug extends Module {

    // --- SETTING GROUPS ---
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgDetection = settings.createGroup("Detection");
    private final SettingGroup sgRender = settings.createGroup("Render");
    private final SettingGroup sgColor = settings.createGroup("Colors");

    // ENUMS
    public enum NotificationMode { None, Chat }
    public enum FilterMode { All, Whitelist, Blacklist }
    public enum NametagMode { Type, Contents, TypeContents, TypeCoordinates, Full }
    public enum ColorMode { Status, Custom }
    public enum EspMode { Off, Both, Sides, Fill }
    public enum PriorityMode { Bottom, Surface, None }

    // --- 1. GENERAL SETTINGS ---
    private final Setting<NotificationMode> notifyMode = sgGeneral.add(new EnumSetting.Builder<NotificationMode>()
        .name("notification-mode")
        .defaultValue(NotificationMode.Chat)
        .build()
    );

    private final Setting<Integer> scanInterval = sgGeneral.add(new IntSetting.Builder()
        .name("scan-interval")
        .description("Scan tick interval (e.g. 5 = 4 times per second).")
        .defaultValue(5)
        .min(1)
        .sliderMin(1)
        .sliderMax(20)
        .build()
    );

    private final Setting<Double> scanRange = sgGeneral.add(new DoubleSetting.Builder()
        .name("scan-range")
        .description("Max block distance from camera to scan for block entities.")
        .defaultValue(64.0)
        .min(8.0)
        .sliderMax(256.0)
        .build()
    );

    private final Setting<Double> renderRange = sgGeneral.add(new DoubleSetting.Builder()
        .name("render-range")
        .description("Max block distance from camera to render ESP & Tracers.")
        .defaultValue(64.0)
        .min(8.0)
        .sliderMax(256.0)
        .build()
    );

    private final Setting<Boolean> freecamUnlimitedRender = sgGeneral.add(new BoolSetting.Builder()
        .name("if-any-freecam-on-render-unlimited")
        .description("Ignore render-range limits while any Freecam module is active.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> trackUninspected = sgGeneral.add(new BoolSetting.Builder()
        .name("track-uninspected")
        .description("Track and mark Block Entities even if server hasn't sent NBT data yet.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> keepGoneEntities = sgGeneral.add(new BoolSetting.Builder()
        .name("keep-gone-until-unload")
        .defaultValue(true)
        .build()
    );

    private final Setting<FilterMode> filterMode = sgGeneral.add(new EnumSetting.Builder<FilterMode>()
        .name("filter-mode")
        .defaultValue(FilterMode.All)
        .build()
    );

    private final Setting<List<String>> blockEntityFilter = sgGeneral.add(new StringListSetting.Builder()
        .name("block-entity-filter")
        .description("Filter block entity names (e.g. chest, shulker_box, barrel, spawner).")
        .defaultValue(List.of("chest", "shulker_box", "barrel", "spawner"))
        .visible(() -> filterMode.get() != FilterMode.All)
        .build()
    );

    private final Setting<Boolean> onlyInteresting = sgGeneral.add(new BoolSetting.Builder()
        .name("only-interesting")
        .description("Only process block entities that contain items or sign text.")
        .defaultValue(false)
        .build()
    );

    // --- 2. DETECTION SETTINGS ---
    private final Setting<Boolean> detectUpdates = sgDetection.add(new BoolSetting.Builder()
        .name("detect-updates")
        .description("Notify in chat when container inventory changes or NBT loads.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> minItemCount = sgDetection.add(new IntSetting.Builder()
        .name("min-item-count")
        .description("Minimum total item count required to mark container as interesting.")
        .defaultValue(1)
        .min(1)
        .sliderMax(64)
        .build()
    );

    private final Setting<List<Item>> itemFilter = sgDetection.add(new ItemListSetting.Builder()
        .name("item-filter")
        .description("Specific items to look for (leave empty for any item).")
        .defaultValue(new ArrayList<>())
        .build()
    );

    // --- 3. RENDER SETTINGS ---
    private final Setting<EspMode> espMode = sgRender.add(new EnumSetting.Builder<EspMode>()
        .name("esp-mode")
        .description("ESP rendering mode for detected block entities.")
        .defaultValue(EspMode.Both)
        .build()
    );

    private final Setting<Boolean> tracers = sgRender.add(new BoolSetting.Builder()
        .name("tracers")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> nametags = sgRender.add(new BoolSetting.Builder()
        .name("nametags")
        .defaultValue(true)
        .build()
    );

    private final Setting<NametagMode> nametagMode = sgRender.add(new EnumSetting.Builder<NametagMode>()
        .name("nametag-mode")
        .defaultValue(NametagMode.TypeContents)
        .visible(nametags::get)
        .build()
    );

    private final Setting<Boolean> showCoordinates = sgRender.add(new BoolSetting.Builder()
        .name("show-coordinates")
        .defaultValue(true)
        .visible(nametags::get)
        .build()
    );

    private final Setting<Boolean> showChunk = sgRender.add(new BoolSetting.Builder()
        .name("show-chunk")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> renderLimit = sgRender.add(new IntSetting.Builder()
        .name("render-limit")
        .description("Maximum number of block entities to render at once.")
        .defaultValue(67)
        .min(1)
        .sliderMin(1)
        .sliderMax(300)
        .build()
    );

    private final Setting<PriorityMode> priorityMode = sgRender.add(new EnumSetting.Builder<PriorityMode>()
        .name("priority-mode")
        .description("Render priority order: Bottom (lowest Y first), Surface (highest Y first), or None (scan order).")
        .defaultValue(PriorityMode.Bottom)
        .build()
    );

    // --- 4. COLOR SETTINGS ---
    private final Setting<ColorMode> colorMode = sgColor.add(new EnumSetting.Builder<ColorMode>()
        .name("color-mode")
        .description("Choose whether to use status-based dynamic colors or custom static colors.")
        .defaultValue(ColorMode.Status)
        .build()
    );

    private final Setting<SettingColor> defaultColor = sgColor.add(new ColorSetting.Builder()
        .name("default-color")
        .defaultValue(new SettingColor(255, 255, 255, 255))
        .visible(() -> colorMode.get() == ColorMode.Status)
        .build()
    );

    private final Setting<SettingColor> uninspectedColor = sgColor.add(new ColorSetting.Builder()
        .name("uninspected-color")
        .description("Color for Block Entities whose NBT has not been sent by server yet.")
        .defaultValue(new SettingColor(170, 170, 170, 255))
        .visible(() -> colorMode.get() == ColorMode.Status && trackUninspected.get())
        .build()
    );

    private final Setting<SettingColor> nbtColor = sgColor.add(new ColorSetting.Builder()
        .name("nbt-color")
        .defaultValue(new SettingColor(255, 215, 0, 255))
        .visible(() -> colorMode.get() == ColorMode.Status)
        .build()
    );

    private final Setting<SettingColor> filteredColor = sgColor.add(new ColorSetting.Builder()
        .name("filtered-item-color")
        .defaultValue(new SettingColor(50, 255, 50, 255))
        .visible(() -> colorMode.get() == ColorMode.Status)
        .build()
    );

    private final Setting<SettingColor> goneColor = sgColor.add(new ColorSetting.Builder()
        .name("gone-color")
        .defaultValue(new SettingColor(255, 50, 50, 180))
        .visible(() -> keepGoneEntities.get() && colorMode.get() == ColorMode.Status)
        .build()
    );

    private final Setting<SettingColor> customEspColor = sgColor.add(new ColorSetting.Builder()
        .name("custom-esp-color")
        .defaultValue(new SettingColor(0, 255, 255, 255))
        .visible(() -> colorMode.get() == ColorMode.Custom)
        .build()
    );

    private final Setting<SettingColor> customTracerColor = sgColor.add(new ColorSetting.Builder()
        .name("custom-tracer-color")
        .defaultValue(new SettingColor(255, 0, 255, 255))
        .visible(() -> colorMode.get() == ColorMode.Custom)
        .build()
    );

    // Trackers
    private final Map<BlockPos, TrackedBlockEntity> trackedMap = new LinkedHashMap<>();
    private final Set<ChunkPos> loadedChunks = new HashSet<>();

    // Reusable allocation-free collections
    private final Set<BlockPos> currentTickPositions = new HashSet<>();
    private final Set<ChunkPos> currentLoadedChunks = new HashSet<>();
    private final List<TrackedBlockEntity> sortedRenderList = new ArrayList<>();

    // State Tracking
    private int tickCounter = 0;
    private NametagMode lastNametagMode = null;
    private Boolean lastShowCoordinates = null;

    public AveBlockEntityDebug(Category category) {
        super(category, "ave-block-entity-debug", "Ultra customizable Block Entity inspection, filter & tracer logger.");
    }

    @Override
    public void onDeactivate() {
        trackedMap.clear();
        loadedChunks.clear();
        currentTickPositions.clear();
        currentLoadedChunks.clear();
        sortedRenderList.clear();
        tickCounter = 0;
        lastNametagMode = null;
        lastShowCoordinates = null;
    }

    private boolean isAnyFreecamActive() {
        boolean meteorFreecam = Modules.get().get(Freecam.class).isActive();
        boolean customFreecamPlus = AveFreecam.isFreecamActive();
        return meteorFreecam || customFreecamPlus;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null) return;

        tickCounter++;
        if (tickCounter < scanInterval.get()) return;
        tickCounter = 0;

        currentTickPositions.clear();
        currentLoadedChunks.clear();

        Vec3d cameraPos = RenderUtils.center;
        double sRange = scanRange.get();
        double scanSq = sRange * sRange;

        int cameraChunkX = ((int) Math.floor(cameraPos.x)) >> 4;
        int cameraChunkZ = ((int) Math.floor(cameraPos.z)) >> 4;
        int chunkRadius = (int) Math.ceil(sRange / 16.0);

        for (int x = -chunkRadius; x <= chunkRadius; x++) {
            for (int z = -chunkRadius; z <= chunkRadius; z++) {
                int cX = cameraChunkX + x;
                int cZ = cameraChunkZ + z;

                WorldChunk chunk = mc.world.getChunkManager().getWorldChunk(cX, cZ);
                if (chunk == null) continue;

                ChunkPos cPos = new ChunkPos(cX, cZ);
                currentLoadedChunks.add(cPos);

                boolean isNewChunkLoad = !loadedChunks.contains(cPos);

                for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
                    BlockPos pos = entry.getKey();
                    BlockEntity be = entry.getValue();

                    if (pos.getSquaredDistance(cameraPos) > scanSq) continue;

                    String rawType = cleanRawType(be.getType().toString());
                    if (!passesBlockEntityFilter(rawType)) continue;

                    InspectionResult inspection = inspectNBT(be);

                    if (onlyInteresting.get() && inspection.isInspected && !inspection.isInteresting) continue;

                    currentTickPositions.add(pos);

                    TrackedBlockEntity existing = trackedMap.get(pos);
                    if (existing == null) {
                        TrackedBlockEntity tracked = new TrackedBlockEntity(
                            pos, rawType, inspection.summary, inspection.isInspected, inspection.hasFilteredItem, cPos, false
                        );
                        trackedMap.put(pos, tracked);

                        String eventType = isNewChunkLoad ? "Chunk" : "Update";
                        sendLog(eventType, tracked, null);
                    } else if (detectUpdates.get() && !existing.isGone) {
                        if (!existing.isInspected && inspection.isInspected || !existing.nbtSummary.equals(inspection.summary)) {
                            String oldSummary = existing.isInspected ? existing.nbtSummary : "Uninspected";
                            existing.nbtSummary = inspection.summary;
                            existing.isInspected = inspection.isInspected;
                            existing.hasFilteredItem = inspection.hasFilteredItem;
                            existing.markDirty();

                            sendLog("Update", existing, oldSummary);
                        }
                    }
                }
            }
        }

        // Cleanup & Handle Gone Events
        Iterator<Map.Entry<BlockPos, TrackedBlockEntity>> it = trackedMap.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, TrackedBlockEntity> entry = it.next();
            BlockPos pos = entry.getKey();
            TrackedBlockEntity tracked = entry.getValue();

            if (!currentLoadedChunks.contains(tracked.chunkPos)) {
                it.remove();
                continue;
            }

            if (!currentTickPositions.contains(pos) && !tracked.isGone) {
                tracked.isGone = true;
                tracked.markDirty();
                sendLog("Gone", tracked, null);

                if (!keepGoneEntities.get()) {
                    it.remove();
                }
            }
        }

        loadedChunks.clear();
        loadedChunks.addAll(currentLoadedChunks);
    }

    private boolean passesBlockEntityFilter(String rawType) {
        FilterMode mode = filterMode.get();
        if (mode == FilterMode.All) return true;

        List<String> filters = blockEntityFilter.get();
        String lowerType = rawType.toLowerCase(Locale.ROOT);

        boolean contains = filters.stream().anyMatch(f -> lowerType.contains(f.toLowerCase(Locale.ROOT)));
        return mode == FilterMode.Whitelist ? contains : !contains;
    }

    private InspectionResult inspectNBT(BlockEntity be) {
        if (be instanceof Inventory inv) {
            Map<String, Integer> itemCounts = new HashMap<>();
            int totalCount = 0;
            boolean hasFilteredItem = false;
            List<Item> targetItems = itemFilter.get();

            boolean hasAnyStack = false;
            for (int i = 0; i < inv.size(); i++) {
                ItemStack stack = inv.getStack(i);
                if (!stack.isEmpty()) {
                    hasAnyStack = true;
                    String name = stack.getItem().getName().getString();
                    int count = stack.getCount();

                    itemCounts.put(name, itemCounts.getOrDefault(name, 0) + count);
                    totalCount += count;

                    if (!targetItems.isEmpty() && targetItems.contains(stack.getItem())) {
                        hasFilteredItem = true;
                    }
                }
            }

            if (!hasAnyStack && inv.isEmpty() && trackUninspected.get()) {
                return new InspectionResult("Uninspected", false, false, false);
            }

            if (totalCount < minItemCount.get()) {
                return new InspectionResult("Empty", true, false, false);
            }

            StringBuilder sb = new StringBuilder();
            itemCounts.forEach((name, count) -> {
                if (sb.length() > 0) sb.append(", ");
                sb.append(count).append("x ").append(name);
            });

            return new InspectionResult(sb.toString(), true, true, hasFilteredItem);
        }

        if (be instanceof SignBlockEntity sign) {
            StringBuilder sb = new StringBuilder("Sign: ");
            boolean hasText = false;
            for (Text line : sign.getFrontText().getMessages(false)) {
                String str = line.getString().trim();
                if (!str.isEmpty()) {
                    if (hasText) sb.append(" / ");
                    sb.append(str);
                    hasText = true;
                }
            }
            return new InspectionResult(hasText ? sb.toString() : "Empty Sign", true, hasText, false);
        }

        return new InspectionResult("", true, false, false);
    }

    private void sendLog(String eventType, TrackedBlockEntity tracked, String oldSummary) {
        if (notifyMode.get() != NotificationMode.Chat || mc.player == null) return;

        Formatting tagColor = switch (eventType) {
            case "Chunk" -> Formatting.AQUA;
            case "Update" -> Formatting.GREEN;
            case "Gone" -> Formatting.RED;
            default -> Formatting.GRAY;
        };

        var msg = Text.literal(" ")
            .append(Text.literal("[").formatted(Formatting.DARK_GRAY))
            .append(Text.literal(eventType).formatted(tagColor, Formatting.BOLD))
            .append(Text.literal("] ").formatted(Formatting.DARK_GRAY));

        if (oldSummary != null) {
            msg.append(Text.literal("{" + oldSummary + " -> " + tracked.nbtSummary + "}").formatted(Formatting.YELLOW));
        } else {
            msg.append(Text.literal(tracked.nbtSummary.isEmpty() ? "{NoNBT}" : "{" + tracked.nbtSummary + "}").formatted(Formatting.YELLOW));
        }

        msg.append(Text.literal(" | ").formatted(Formatting.DARK_GRAY))
            .append(Text.literal(tracked.rawType).formatted(Formatting.LIGHT_PURPLE));

        if (showChunk.get()) {
            msg.append(Text.literal(" | ").formatted(Formatting.DARK_GRAY))
                .append(Text.literal(String.format("Chunk [%d, %d]", tracked.chunkPos.x, tracked.chunkPos.z)).formatted(Formatting.GRAY));
        }

        msg.append(Text.literal(" | ").formatted(Formatting.DARK_GRAY))
            .append(Text.literal(String.format("[%d, %d, %d]", tracked.pos.getX(), tracked.pos.getY(), tracked.pos.getZ())).formatted(Formatting.WHITE));

        mc.player.sendMessage(msg, false);
    }

    private void prepareSortedRenderList(Vec3d cameraPos, boolean unlimited, double renderSq) {
        sortedRenderList.clear();

        for (TrackedBlockEntity tracked : trackedMap.values()) {
            if (!unlimited && tracked.pos.getSquaredDistance(cameraPos) > renderSq) continue;
            sortedRenderList.add(tracked);
        }

        // Pengurutan berdasarkan PriorityMode
        switch (priorityMode.get()) {
            case Bottom -> sortedRenderList.sort(Comparator.comparingInt(a -> a.pos.getY()));
            case Surface -> sortedRenderList.sort((a, b) -> Integer.compare(b.pos.getY(), a.pos.getY()));
            case None -> {} // Pertahankan urutan scan chunk bawaan
        }
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (mc.world == null || mc.player == null) return;

        Vec3d cameraPos = RenderUtils.center;
        boolean unlimited = freecamUnlimitedRender.get() && isAnyFreecamActive();
        double renderSq = renderRange.get() * renderRange.get();

        prepareSortedRenderList(cameraPos, unlimited, renderSq);

        int maxRender = renderLimit.get();
        int count = 0;

        for (TrackedBlockEntity tracked : sortedRenderList) {
            if (count >= maxRender) break;
            count++;

            Color espColor;
            Color tracerColor;

            if (colorMode.get() == ColorMode.Custom) {
                espColor = customEspColor.get();
                tracerColor = customTracerColor.get();
            } else {
                Color statusColor;
                if (tracked.isGone) {
                    statusColor = goneColor.get();
                } else if (!tracked.isInspected) {
                    statusColor = uninspectedColor.get();
                } else if (tracked.hasFilteredItem) {
                    statusColor = filteredColor.get();
                } else if (!tracked.nbtSummary.isEmpty() && !tracked.nbtSummary.contains("Empty")) {
                    statusColor = nbtColor.get();
                } else {
                    statusColor = defaultColor.get();
                }
                espColor = statusColor;
                tracerColor = statusColor;
            }

            Box box = new Box(tracked.pos);

            // 1. Render ESP
            EspMode mode = espMode.get();
            if (mode != EspMode.Off) {
                ShapeMode shapeMode = switch (mode) {
                    case Sides -> ShapeMode.Lines;
                    case Fill -> ShapeMode.Sides;
                    default -> ShapeMode.Both;
                };

                Color fill = new Color(espColor.r, espColor.g, espColor.b, 35);
                event.renderer.box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, fill, espColor, shapeMode, 0);
            }

            // 2. Render Tracer
            if (tracers.get()) {
                Vec3d targetCenter = box.getCenter();
                event.renderer.line(cameraPos.x, cameraPos.y, cameraPos.z, targetCenter.x, targetCenter.y, targetCenter.z, tracerColor);
            }
        }
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.world == null || mc.player == null || !nametags.get()) return;

        TextRenderer tr = TextRenderer.get();
        if (tr == null) return;

        Vec3d cameraPos = RenderUtils.center;
        boolean unlimited = freecamUnlimitedRender.get() && isAnyFreecamActive();
        double renderSq = renderRange.get() * renderRange.get();

        NametagMode currentMode = nametagMode.get();
        boolean currentShowCoords = showCoordinates.get();
        boolean settingsChanged = lastNametagMode != currentMode || !Objects.equals(lastShowCoordinates, currentShowCoords);

        if (settingsChanged) {
            lastNametagMode = currentMode;
            lastShowCoordinates = currentShowCoords;
        }

        Vector3d pos2D = new Vector3d();
        int maxRender = renderLimit.get();
        int count = 0;

        for (TrackedBlockEntity tracked : sortedRenderList) {
            if (count >= maxRender) break;
            count++;

            pos2D.set(tracked.pos.getX() + 0.5, tracked.pos.getY() + 1.2, tracked.pos.getZ() + 0.5);

            if (NametagUtils.to2D(pos2D, 1.2)) {
                NametagUtils.begin(pos2D);

                if (settingsChanged) {
                    tracked.markDirty();
                }

                String display = tracked.getNametagText(currentMode, currentShowCoords);
                double width = tracked.getNametagWidth(tr, currentMode, currentShowCoords);
                Color col = tracked.isGone ? goneColor.get() : (!tracked.isInspected ? uninspectedColor.get() : (tracked.hasFilteredItem ? filteredColor.get() : Color.WHITE));

                tr.render(display, -width / 2.0, 0, col, true);

                NametagUtils.end();
            }
        }
    }

    private String cleanRawType(String raw) {
        if (raw.contains("BlockEntityType[")) {
            return raw.replace("BlockEntityType[", "").replace("]", "").replace("minecraft:", "");
        }
        return raw;
    }

    private static class InspectionResult {
        final String summary;
        final boolean isInspected;
        final boolean isInteresting;
        final boolean hasFilteredItem;

        InspectionResult(String summary, boolean isInspected, boolean isInteresting, boolean hasFilteredItem) {
            this.summary = summary;
            this.isInspected = isInspected;
            this.isInteresting = isInteresting;
            this.hasFilteredItem = hasFilteredItem;
        }
    }

    private static class TrackedBlockEntity {
        final BlockPos pos;
        final String rawType;
        String nbtSummary;
        boolean isInspected;
        boolean hasFilteredItem;
        final ChunkPos chunkPos;
        boolean isGone;

        // Nametag Caching Data
        private String cachedNametag = null;
        private double cachedNametagWidth = -1;
        private boolean isDirty = true;

        TrackedBlockEntity(BlockPos pos, String rawType, String nbtSummary, boolean isInspected, boolean hasFilteredItem, ChunkPos chunkPos, boolean isGone) {
            this.pos = pos;
            this.rawType = rawType;
            this.nbtSummary = nbtSummary;
            this.isInspected = isInspected;
            this.hasFilteredItem = hasFilteredItem;
            this.chunkPos = chunkPos;
            this.isGone = isGone;
        }

        void markDirty() {
            this.isDirty = true;
        }

        String getNametagText(NametagMode mode, boolean showCoordinates) {
            if (isDirty || cachedNametag == null) {
                updateCache(TextRenderer.get(), mode, showCoordinates);
            }
            return cachedNametag;
        }

        double getNametagWidth(TextRenderer tr, NametagMode mode, boolean showCoordinates) {
            if (isDirty || cachedNametagWidth < 0) {
                updateCache(tr, mode, showCoordinates);
            }
            return cachedNametagWidth;
        }

        private void updateCache(TextRenderer tr, NametagMode mode, boolean showCoordinates) {
            StringBuilder sb = new StringBuilder();

            switch (mode) {
                case Type -> sb.append(rawType);
                case Contents -> sb.append(nbtSummary.isEmpty() ? "Empty" : nbtSummary);
                case TypeContents -> {
                    sb.append(rawType);
                    if (!nbtSummary.isEmpty()) sb.append(" [").append(nbtSummary).append("]");
                }
                case TypeCoordinates -> sb.append(rawType);
                case Full -> {
                    sb.append(rawType);
                    if (!nbtSummary.isEmpty()) sb.append(" [").append(nbtSummary).append("]");
                }
            }

            if (showCoordinates || mode == NametagMode.TypeCoordinates || mode == NametagMode.Full) {
                sb.append(String.format(" [%d, %d, %d]", pos.getX(), pos.getY(), pos.getZ()));
            }

            if (isGone) sb.append(" (GONE)");

            this.cachedNametag = sb.toString();
            this.cachedNametagWidth = tr != null ? tr.getWidth(this.cachedNametag) : 0;
            this.isDirty = false;
        }
    }
}
