package com.ave.addon.modules.hud;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

@SuppressWarnings({"unused"})
public class AveRegionMap extends Module {
    private static final Logger LOG = LoggerFactory.getLogger("AVE-Addon");

    // --- SETTING GROUPS ---
    private final SettingGroup sgDisplay = settings.createGroup("Display");
    private final SettingGroup sgPosition = settings.createGroup("Position & Size");
    private final SettingGroup sgMapConfig = settings.createGroup("Map World Config");
    private final SettingGroup sgIndicator = settings.createGroup("Player Indicator");
    private final SettingGroup sgVisual = settings.createGroup("Visual & Text");
    private final SettingGroup sgTheme = settings.createGroup("Theme");

    // --- REGION COLORS (THEME) ---
    private final SettingGroup sgContinentColors = settings.createGroup("Continent Colors");
    private final SettingGroup sgCategoryColors = settings.createGroup("Category Colors");

    private final Setting<SettingColor> colorEuCentral = sgContinentColors.add(new ColorSetting.Builder().name("eu-central").defaultValue(new SettingColor(159, 206, 99, 255)).build());
    private final Setting<SettingColor> colorEuWest = sgContinentColors.add(new ColorSetting.Builder().name("eu-west").defaultValue(new SettingColor(0, 166, 99, 255)).build());
    private final Setting<SettingColor> colorNaEast = sgContinentColors.add(new ColorSetting.Builder().name("na-east").defaultValue(new SettingColor(79, 173, 234, 255)).build());
    private final Setting<SettingColor> colorNaWest = sgContinentColors.add(new ColorSetting.Builder().name("na-west").defaultValue(new SettingColor(47, 110, 186, 255)).build());
    private final Setting<SettingColor> colorAsia = sgContinentColors.add(new ColorSetting.Builder().name("asia").defaultValue(new SettingColor(245, 194, 66, 255)).build());
    private final Setting<SettingColor> colorOceania = sgContinentColors.add(new ColorSetting.Builder().name("oceania").defaultValue(new SettingColor(252, 136, 3, 255)).build());

    private final Setting<SettingColor> colorGlitched = sgCategoryColors.add(new ColorSetting.Builder().name("glitched").defaultValue(new SettingColor(190, 60, 220, 255)).build());
    private final Setting<SettingColor> colorMediaBaltop = sgCategoryColors.add(new ColorSetting.Builder().name("media-baltop").defaultValue(new SettingColor(70, 130, 220, 255)).build());
    private final Setting<SettingColor> colorMediaOther = sgCategoryColors.add(new ColorSetting.Builder().name("media-other").defaultValue(new SettingColor(170, 170, 170, 255)).build());
    private final Setting<SettingColor> colorEmptyRegion = sgCategoryColors.add(new ColorSetting.Builder().name("empty-region").defaultValue(new SettingColor(0, 0, 0, 0)).build());
    private final BoolSetting add = sgDisplay.add(new BoolSetting.Builder()
        .name("test-on-center")
        .description("Temporarily force map rendering position to center (0, 0) for testing.")
        .defaultValue(false)
        .build()
    );

    public enum IndicatorShape {
        ARROW,
        TRIANGLE,
        CIRCLE,
        DOT
    }

    public enum HighlightStyle {
        BORDER,
        FILL,
        BOTH
    }

    // --- 1. DISPLAY SETTINGS ---
    private final Setting<Boolean> showBackground = sgDisplay.add(new BoolSetting.Builder()
        .name("show-background")
        .description("Render the map background panel.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> enableGrid = sgDisplay.add(new BoolSetting.Builder()
        .name("enable-grid")
        .description("Draw grid lines between regions.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showRegionNumbers = sgDisplay.add(new BoolSetting.Builder()
        .name("show-region-numbers")
        .description("Display region numbers inside map cells.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> enableCoordinates = sgDisplay.add(new BoolSetting.Builder()
        .name("enable-coordinates")
        .description("Display player coordinates below the map.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> enableCurrentRegionText = sgDisplay.add(new BoolSetting.Builder()
        .name("enable-current-region")
        .description("Display the current region information text.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showCurrentRegionBox = sgDisplay.add(new BoolSetting.Builder()
        .name("highlight-current-region-box")
        .description("Highlight the cell outline of the region the player is currently in.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showLegend = sgDisplay.add(new BoolSetting.Builder()
        .name("show-legend")
        .description("Display the map continent legend.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> enablePlayerIndicator = sgDisplay.add(new BoolSetting.Builder()
        .name("enable-player-indicator")
        .description("Show player position arrow indicator on the map.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> advancedMap = sgDisplay.add(new BoolSetting.Builder()
        .name("advanced-region-map")
        .description("Use advanced Media / Baltop / Glitched region category mapping.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> hideOutsideMap = sgDisplay.add(new BoolSetting.Builder()
        .name("hide-outside-map")
        .description("Hide the map HUD entirely when player is outside the configured map bounds.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> hideWhenF1 = sgDisplay.add(new BoolSetting.Builder()
        .name("hide-when-f1")
        .description("Hide the map HUD when the F1 menu/HUD is hidden.")
        .defaultValue(true)
        .build()
    );

    // --- 2. POSITION & SIZE SETTINGS ---
    private final Setting<Boolean> lockPosition = sgPosition.add(new BoolSetting.Builder()
        .name("lock-position")
        .description("Prevent accidental position edits.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Integer> mapPosX = sgPosition.add(new IntSetting.Builder()
        .name("position-x")
        .description("Horizontal position of the region map on screen.")
        .defaultValue(15)
        .min(0)
        .sliderMax(1920)
        .visible(() -> !lockPosition.get())
        .build()
    );

    private final Setting<Integer> mapPosY = sgPosition.add(new IntSetting.Builder()
        .name("position-y")
        .description("Vertical position of the region map on screen.")
        .defaultValue(15)
        .min(0)
        .sliderMax(1080)
        .visible(() -> !lockPosition.get())
        .build()
    );

    private final Setting<Integer> cellSize = sgPosition.add(new IntSetting.Builder()
        .name("cell-size")
        .description("Size of each map grid cell in pixels.")
        .defaultValue(22)
        .min(10)
        .max(50)
        .sliderMin(10)
        .sliderMax(50)
        .build()
    );

    private final Setting<Integer> mapPadding = sgPosition.add(new IntSetting.Builder()
        .name("map-padding")
        .description("Padding between the map boundary and inner content.")
        .defaultValue(1)
        .min(0)
        .max(10)
        .sliderMax(10)
        .build()
    );

    private final Setting<Boolean> fadeWhenGuiOpen = sgPosition.add(new BoolSetting.Builder()
        .name("fade-when-gui-open")
        .description("Reduce map opacity when a screen/GUI is opened.")
        .defaultValue(false)
        .build()
    );

    // --- 3. MAP WORLD CONFIG SETTINGS ---
    private final Setting<Double> regionWorldSize = sgMapConfig.add(new DoubleSetting.Builder()
        .name("region-world-size")
        .description("The size of each region in world blocks/coordinates.")
        .defaultValue(50000.0)
        .min(1000.0)
        .sliderMax(100000.0)
        .build()
    );

    private final Setting<Double> worldMapOffsetX = sgMapConfig.add(new DoubleSetting.Builder()
        .name("world-map-offset-x")
        .description("World coordinate offset along X-axis.")
        .defaultValue(225000.0)
        .sliderMax(500000.0)
        .build()
    );

    private final Setting<Double> worldMapOffsetZ = sgMapConfig.add(new DoubleSetting.Builder()
        .name("world-map-offset-z")
        .description("World coordinate offset along Z-axis.")
        .defaultValue(225000.0)
        .sliderMax(500000.0)
        .build()
    );

    // --- 4. PLAYER INDICATOR SETTINGS ---
    private final Setting<Integer> indicatorSize = sgIndicator.add(new IntSetting.Builder()
        .name("indicator-size")
        .description("Size of the player arrow indicator.")
        .defaultValue(8)
        .min(2)
        .max(20)
        .sliderMax(20)
        .visible(enablePlayerIndicator::get)
        .build()
    );

    private final Setting<Boolean> rotateIndicator = sgIndicator.add(new BoolSetting.Builder()
        .name("rotate-indicator")
        .description("Rotate the player indicator according to camera yaw direction.")
        .defaultValue(true)
        .visible(enablePlayerIndicator::get)
        .build()
    );

    private final Setting<IndicatorShape> indicatorShape = sgIndicator.add(new EnumSetting.Builder<IndicatorShape>()
        .name("indicator-shape")
        .description("Visual shape of the player indicator.")
        .defaultValue(IndicatorShape.ARROW)
        .visible(enablePlayerIndicator::get)
        .build()
    );

    private final Setting<Boolean> indicatorOutline = sgIndicator.add(new BoolSetting.Builder()
        .name("indicator-outline")
        .description("Render a border outline around player indicator.")
        .defaultValue(true)
        .visible(enablePlayerIndicator::get)
        .build()
    );

    private final Setting<SettingColor> indicatorOutlineColor = sgIndicator.add(new ColorSetting.Builder()
        .name("indicator-outline-color")
        .defaultValue(new SettingColor(0, 0, 0, 255))
        .visible(() -> enablePlayerIndicator.get() && indicatorOutline.get())
        .build()
    );

    // --- 5. VISUAL & TEXT SETTINGS ---
    private final Setting<Double> mapScale = sgPosition.add(new DoubleSetting.Builder()
        .name("map-scale")
        .description("Scale the entire HUD map visual size.")
        .defaultValue(1.0)
        .min(0.5)
        .max(3.0)
        .sliderMin(0.5)
        .sliderMax(3.0)
        .build()
    );

    private final Setting<Integer> cellGap = sgPosition.add(new IntSetting.Builder()
        .name("cell-gap")
        .description("Gap/spacing between grid cells in pixels.")
        .defaultValue(1)
        .min(0)
        .max(5)
        .sliderMax(5)
        .build()
    );

    private final Setting<Double> guiFadeAmount = sgPosition.add(new DoubleSetting.Builder()
        .name("gui-fade-amount")
        .description("Opacity multiplier when a GUI screen is open.")
        .defaultValue(0.4)
        .min(0.0)
        .max(1.0)
        .sliderMax(1.0)
        .visible(fadeWhenGuiOpen::get)
        .build()
    );

    private final Setting<Double> mapTransparency = sgVisual.add(new DoubleSetting.Builder()
        .name("transparency")
        .description("Map background and cell transparency level.")
        .defaultValue(0.75)
        .min(0.1)
        .max(1.0)
        .sliderMin(0.1)
        .sliderMax(1.0)
        .build()
    );

    private final Setting<Double> borderThickness = sgVisual.add(new DoubleSetting.Builder()
        .name("border-thickness")
        .description("Thickness of grid lines.")
        .defaultValue(1.0)
        .min(0.5)
        .max(5.0)
        .sliderMax(5.0)
        .visible(enableGrid::get)
        .build()
    );

    private final Setting<Double> labelTextSize = sgVisual.add(new DoubleSetting.Builder()
        .name("label-size")
        .description("Scale of the numbers displayed inside grid cells and info labels.")
        .defaultValue(0.9)
        .min(0.4)
        .max(2.5)
        .sliderMin(0.4)
        .sliderMax(2.5)
        .build()
    );

    private final Setting<String> posTextFormat = sgVisual.add(new StringSetting.Builder()
        .name("position-format")
        .description("Format of position text. Placeholders: {x}, {z}")
        .defaultValue("Position: X: {x}, Z: {z}")
        .visible(enableCoordinates::get)
        .build()
    );

    private final Setting<String> regionTextFormat = sgVisual.add(new StringSetting.Builder()
        .name("region-format")
        .description("Format of region text. Placeholders: {region}, {continent}")
        .defaultValue("Region: {region} ({continent})")
        .visible(enableCurrentRegionText::get)
        .build()
    );

    // --- 6. THEME SETTINGS ---
    private final Setting<SettingColor> mapBackgroundColor = sgTheme.add(new ColorSetting.Builder()
        .name("background-color")
        .description("Map background color.")
        .defaultValue(new SettingColor(25, 25, 25, 180))
        .visible(showBackground::get)
        .build()
    );

    private final Setting<SettingColor> gridLineColor = sgTheme.add(new ColorSetting.Builder()
        .name("grid-color")
        .description("Grid border line color.")
        .defaultValue(new SettingColor(15, 15, 15, 255))
        .visible(enableGrid::get)
        .build()
    );

    private final Setting<SettingColor> textColor = sgTheme.add(new ColorSetting.Builder()
        .name("text-color")
        .description("Color of region numbers and info text.")
        .defaultValue(new SettingColor(255, 255, 255, 255))
        .build()
    );

    private final Setting<SettingColor> legendTextColor = sgTheme.add(new ColorSetting.Builder()
        .name("legend-text-color")
        .description("Color of legend text labels.")
        .defaultValue(new SettingColor(255, 255, 255, 255))
        .visible(showLegend::get)
        .build()
    );

    private final Setting<HighlightStyle> highlightStyle = sgDisplay.add(new EnumSetting.Builder<HighlightStyle>()
        .name("highlight-style")
        .description("Style used to highlight player's current region.")
        .defaultValue(HighlightStyle.BORDER)
        .visible(showCurrentRegionBox::get)
        .build()
    );

    private final Setting<Double> highlightThickness = sgVisual.add(new DoubleSetting.Builder()
        .name("highlight-thickness")
        .description("Border thickness for current region highlight.")
        .defaultValue(2.0)
        .min(1.0)
        .max(5.0)
        .sliderMax(5.0)
        .visible(showCurrentRegionBox::get)
        .build()
    );

    private final Setting<SettingColor> currentRegionColor = sgTheme.add(new ColorSetting.Builder()
        .name("current-region-color")
        .description("Color used to highlight current active region cell.")
        .defaultValue(new SettingColor(255, 255, 0, 255))
        .visible(showCurrentRegionBox::get)
        .build()
    );

    private final Setting<SettingColor> playerIndicatorColor = sgTheme.add(new ColorSetting.Builder()
        .name("player-color")
        .description("Player directional arrow color.")
        .defaultValue(new SettingColor(255, 50, 50, 255))
        .visible(enablePlayerIndicator::get)
        .build()
    );

    private final Setting<Boolean> debugMode = sgDisplay.add(new BoolSetting.Builder()
        .name("debug-mode")
        .description("Render raw grid indices (Grid X/Z) below the map.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> testOnCenter = add;

    // --- DATA ENGINE ---
    private final MapDataManager mapData = new MapDataManager();

    public AveRegionMap(Category category) {
        super(category, "ave-region-map", "Ultra customizable regional grid map HUD for DonutSMP and custom servers.");
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.player == null || mc.world == null) return;
        if (hideWhenF1.get() && mc.options.hudHidden) return;

        try {
            Vec3d playerPos = testOnCenter.get()
                ? new Vec3d(0.0, mc.player.getY(), 0.0)
                : new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ());

            double rSize = regionWorldSize.get();
            double offsetX = worldMapOffsetX.get();
            double offsetZ = worldMapOffsetZ.get();

            int gridX = (int) Math.floor((playerPos.x + offsetX) / rSize);
            int gridZ = (int) Math.floor((playerPos.z + offsetZ) / rSize);
            boolean isInsideMap = gridX >= 0 && gridX < mapData.GRID_COLS && gridZ >= 0 && gridZ < mapData.GRID_ROWS;

            if (hideOutsideMap.get() && !isInsideMap) return;

            double scale = mapScale.get();
            int cSize = (int) (cellSize.get() * scale);
            int gap = (int) (cellGap.get() * scale);
            int pad = (int) (mapPadding.get() * scale);

            double baseAlpha = mapTransparency.get();
            if (fadeWhenGuiOpen.get() && mc.currentScreen != null) {
                baseAlpha *= guiFadeAmount.get();
            }

            int mX = mapPosX.get();
            int mY = mapPosY.get();
            int mapWidth = mapData.GRID_COLS * (cSize + gap) - gap;
            int mapHeight = mapData.GRID_ROWS * (cSize + gap) - gap;

            // --- 1. RENDER BACKGROUND ---
            if (showBackground.get()) {
                SettingColor bgSetting = mapBackgroundColor.get();
                Color bgColor = new Color(bgSetting.r, bgSetting.g, bgSetting.b, (int) (baseAlpha * 255.0));

                Renderer2D.COLOR.begin();
                Renderer2D.COLOR.quad(mX - pad, mY - pad, mapWidth + (pad * 2), mapHeight + (pad * 2), bgColor);
                Renderer2D.COLOR.render();
            }

            // --- 2. RENDER CELLS & CURRENT REGION HIGHLIGHT ---
            boolean legacy = !advancedMap.get();
            Renderer2D.COLOR.begin();

            for (int r = 0; r < mapData.GRID_ROWS; r++) {
                for (int c = 0; c < mapData.GRID_COLS; c++) {
                    int index = r * mapData.GRID_COLS + c;
                    RegionInfo info = mapData.regionMap.get(index);
                    if (info == null) continue;

                    Color cellCol = legacy ? mapData.getCustomContinentColor(info.continentType, this)
                        : mapData.getCustomCategoryColor(info.category, this);

                    int cellX = mX + c * (cSize + gap);
                    int cellY = mY + r * (cSize + gap);

                    if (cellCol != null && cellCol.a > 0) {
                        Color fill = new Color(cellCol.r, cellCol.g, cellCol.b, (int) (baseAlpha * (cellCol.a / 255.0) * 255.0));
                        Renderer2D.COLOR.quad(cellX, cellY, cSize, cSize, fill);
                    }

                    // Highlight Current Region
                    if (showCurrentRegionBox.get() && isInsideMap && c == gridX && r == gridZ) {
                        Color currentBoxCol = new Color(currentRegionColor.get());
                        HighlightStyle style = highlightStyle.get();
                        int hThick = (int) Math.round(highlightThickness.get() * scale);

                        if (style == HighlightStyle.FILL || style == HighlightStyle.BOTH) {
                            Color fillHigh = new Color(currentBoxCol.r, currentBoxCol.g, currentBoxCol.b, 80);
                            Renderer2D.COLOR.quad(cellX, cellY, cSize, cSize, fillHigh);
                        }

                        if (style == HighlightStyle.BORDER || style == HighlightStyle.BOTH) {
                            Renderer2D.COLOR.quad(cellX, cellY, cSize, hThick, currentBoxCol);
                            Renderer2D.COLOR.quad(cellX, cellY + cSize - hThick, cSize, hThick, currentBoxCol);
                            Renderer2D.COLOR.quad(cellX, cellY, hThick, cSize, currentBoxCol);
                            Renderer2D.COLOR.quad(cellX + cSize - hThick, cellY, hThick, cSize, currentBoxCol);
                        }
                    }
                }
            }

            // --- 3. RENDER GRID LINES ---
            if (enableGrid.get()) {
                SettingColor gCol = gridLineColor.get();
                int bThick = Math.max(1, (int) Math.round(borderThickness.get() * scale));

                for (int i = 0; i <= mapData.GRID_COLS; i++) {
                    Renderer2D.COLOR.quad(mX + i * (cSize + gap), mY, bThick, mapHeight, gCol);
                }
                for (int i = 0; i <= mapData.GRID_ROWS; i++) {
                    Renderer2D.COLOR.quad(mX, mY + i * (cSize + gap), mapWidth, bThick, gCol);
                }
            }

            // --- 4. PLAYER INDICATOR ---
            if (enablePlayerIndicator.get() && isInsideMap) {
                double cellXRatio = ((playerPos.x + offsetX) - (gridX * rSize)) / rSize;
                double cellZRatio = ((playerPos.z + offsetZ) - (gridZ * rSize)) / rSize;

                cellXRatio = MathHelper.clamp(cellXRatio, 0.0, 1.0);
                cellZRatio = MathHelper.clamp(cellZRatio, 0.0, 1.0);

                int pX = mX + gridX * (cSize + gap) + (int) (cellXRatio * cSize);
                int pY = mY + gridZ * (cSize + gap) + (int) (cellZRatio * cSize);

                double angle = rotateIndicator.get() ? Math.toRadians(-mc.player.getYaw() - 90.0) : Math.toRadians(-90.0);
                int indSize = (int) (indicatorSize.get() * scale);

                renderCustomIndicator(pX, pY, angle, playerIndicatorColor.get(), indSize, indicatorShape.get(), indicatorOutline.get(), indicatorOutlineColor.get());
            }
            Renderer2D.COLOR.render();

            // --- 5. RENDER TEXTS, NUMBERS & LEGEND ---
            TextRenderer tr = TextRenderer.get();
            if (tr != null) {
                Color fontCol = textColor.get();
                double fontScale = labelTextSize.get() * scale;

                // 5.1 Region Numbers inside Cells (CENTER PIVOT PERFECTED)
                if (showRegionNumbers.get()) {
                    for (int r = 0; r < mapData.GRID_ROWS; r++) {
                        for (int c = 0; c < mapData.GRID_COLS; c++) {
                            RegionInfo info = mapData.regionMap.get(r * mapData.GRID_COLS + c);
                            if (info != null) {
                                String numStr = String.valueOf(info.regionId);

                                double textW = tr.getWidth(numStr) * fontScale;
                                double textH = tr.getHeight() * fontScale;

                                int cellX = mX + c * (cSize + gap);
                                int cellY = mY + r * (cSize + gap);

                                // Dynamic Center Calculation
                                double cX = cellX + (cSize - textW) / 2.0;
                                double cY = cellY + (cSize - textH) / 2.0;

                                tr.render(numStr, cX, cY, fontCol, false);
                            }
                        }
                    }
                }

                // 5.2 Dynamic Text Y-Offset Calculator Below Map
                double textY = mY + mapHeight + (8 * scale);
                double lineSpacing = (tr.getHeight() * fontScale) + (3 * scale);

                // Debug Info
                if (debugMode.get()) {
                    String debugStr = String.format("Debug Grid: [X: %d, Z: %d] | Inside: %b", gridX, gridZ, isInsideMap);
                    tr.render(debugStr, mX, textY, Color.YELLOW, false);
                    textY += lineSpacing;
                }

                // Player Coordinates Text
                if (enableCoordinates.get()) {
                    String posStr = posTextFormat.get()
                        .replace("{x}", String.valueOf((int) playerPos.x))
                        .replace("{z}", String.valueOf((int) playerPos.z));

                    tr.render(posStr, mX, textY, fontCol, false);
                    textY += lineSpacing;
                }

                // Current Region Text
                if (enableCurrentRegionText.get()) {
                    int regionId = mapData.getRegionAt(playerPos.x, playerPos.z, rSize, offsetX, offsetZ);
                    if (regionId != -1) {
                        String regStr = regionTextFormat.get()
                            .replace("{region}", String.valueOf(regionId))
                            .replace("{continent}", mapData.getContinentName(playerPos.x, playerPos.z, rSize, offsetX, offsetZ));

                        tr.render(regStr, mX, textY, fontCol, false);
                        textY += lineSpacing;
                    }
                }

                // Dynamic Legend Below Map
                if (showLegend.get()) {
                    Color legFontCol = legendTextColor.get();
                    int legendBoxSize = (int) Math.max(8, 12 * fontScale);

                    if (legacy) {
                        String[] names = mapData.CONTINENT_NAMES;
                        Color[] colors = {
                            colorEuCentral.get(),
                            colorEuWest.get(),
                            colorNaEast.get(),
                            colorNaWest.get(),
                            colorAsia.get(),
                            colorOceania.get()
                        };

                        for (int i = 0; i < names.length; i++) {
                            Renderer2D.COLOR.begin();
                            Renderer2D.COLOR.quad(mX, textY, legendBoxSize, legendBoxSize, colors[i]);
                            Renderer2D.COLOR.render();

                            tr.render(names[i], mX + legendBoxSize + 4, textY, legFontCol, false);
                            textY += lineSpacing;
                        }
                    } else {
                        RegionCategory[] cats = RegionCategory.legendCategories();
                        Color[] colors = {
                            colorGlitched.get(),
                            colorMediaBaltop.get(),
                            colorMediaOther.get()
                        };

                        for (int i = 0; i < cats.length; i++) {
                            Renderer2D.COLOR.begin();
                            Renderer2D.COLOR.quad(mX, textY, legendBoxSize, legendBoxSize, colors[i]);
                            Renderer2D.COLOR.render();

                            tr.render(cats[i].label, mX + legendBoxSize + 4, textY, legFontCol, false);
                            textY += lineSpacing;
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOG.error("Error rendering AveRegionMap: ", e);
        }
    }

    private void renderCustomIndicator(int cX, int cY, double angle, Color col, int size, IndicatorShape shape, boolean outline, Color outlineCol) {
        int radius = size / 2;

        switch (shape) {
            case DOT -> {
                if (outline) Renderer2D.COLOR.quad(cX - radius - 1, cY - radius - 1, size + 2, size + 2, outlineCol);
                Renderer2D.COLOR.quad(cX - radius, cY - radius, size, size, col);
            }
            case CIRCLE -> {
                if (outline) {
                    fillCircle(cX, cY, radius + 1, outlineCol);
                }
                fillCircle(cX, cY, radius, col);
            }
            case TRIANGLE -> {
                int tipX = cX + (int) (Math.cos(angle) * size);
                int tipY = cY - (int) (Math.sin(angle) * size);

                double lAngle = angle + Math.toRadians(135.0);
                double rAngle = angle - Math.toRadians(135.0);

                int lX = cX + (int) (Math.cos(lAngle) * size);
                int lY = cY - (int) (Math.sin(lAngle) * size);
                int rX = cX + (int) (Math.cos(rAngle) * size);
                int rY = cY - (int) (Math.sin(rAngle) * size);

                if (outline) {
                    fillTriangle(tipX, tipY, lX, lY, rX, rY, outlineCol, 1);
                }
                fillTriangle(tipX, tipY, lX, lY, rX, rY, col, 0);
            }
            case ARROW -> {
                int tipX = cX + (int) (Math.cos(angle) * size);
                int tipY = cY - (int) (Math.sin(angle) * size);

                double lAngle = angle + Math.toRadians(140.0);
                double rAngle = angle - Math.toRadians(140.0);

                int lX = cX + (int) (Math.cos(lAngle) * size);
                int lY = cY - (int) (Math.sin(lAngle) * size);
                int rX = cX + (int) (Math.cos(rAngle) * size);
                int rY = cY - (int) (Math.sin(rAngle) * size);

                int notchX = cX - (int) (Math.cos(angle) * (size * 0.3));
                int notchY = cY + (int) (Math.sin(angle) * (size * 0.3));

                if (outline) {
                    fillTriangle(tipX, tipY, lX, lY, notchX, notchY, outlineCol, 1);
                    fillTriangle(tipX, tipY, rX, rY, notchX, notchY, outlineCol, 1);
                }
                fillTriangle(tipX, tipY, lX, lY, notchX, notchY, col, 0);
                fillTriangle(tipX, tipY, rX, rY, notchX, notchY, col, 0);
            }
        }
    }

    private void fillCircle(int cx, int cy, int radius, Color color) {
        for (int y = -radius; y <= radius; y++) {
            for (int x = -radius; x <= radius; x++) {
                if (x * x + y * y <= radius * radius) {
                    Renderer2D.COLOR.quad(cx + x, cy + y, 1, 1, color);
                }
            }
        }
    }

    private void fillTriangle(int x1, int y1, int x2, int y2, int x3, int y3, Color color, int expand) {
        int minY = Math.min(y1, Math.min(y2, y3)) - expand;
        int maxY = Math.max(y1, Math.max(y2, y3)) + expand;

        for (int scanY = minY; scanY <= maxY; scanY++) {
            int minX = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;

            int[] intersect = {
                getEdgeIntersection(x1, y1, x2, y2, scanY),
                getEdgeIntersection(x2, y2, x3, y3, scanY),
                getEdgeIntersection(x3, y3, x1, y1, scanY)
            };

            for (int ix : intersect) {
                if (ix != Integer.MAX_VALUE) {
                    minX = Math.min(minX, ix);
                    maxX = Math.max(maxX, ix);
                }
            }

            if (minX <= maxX && minX != Integer.MAX_VALUE) {
                Renderer2D.COLOR.quad(minX - expand, scanY, (maxX - minX + 1) + (expand * 2), 1, color);
            }
        }
    }

    private int getEdgeIntersection(int x1, int y1, int x2, int y2, int scanY) {
        if (scanY >= Math.min(y1, y2) && scanY <= Math.max(y1, y2)) {
            if (y1 == y2) return (x1 + x2) / 2;
            return x1 + (x2 - x1) * (scanY - y1) / (y2 - y1);
        }
        return Integer.MAX_VALUE;
    }

    private enum RegionCategory {
        NONE("", null),
        GLITCHED("Glitched (no rtp spots)", new Color(190, 60, 220, 255)),
        MEDIA_BALTOP("Good for media / baltop", new Color(70, 130, 220, 255)),
        MEDIA_OTHER("Good for media / other bases", new Color(170, 170, 170, 255));

        final String label;
        final Color color;

        RegionCategory(String label, Color color) {
            this.label = label;
            this.color = color;
        }

        static RegionCategory[] legendCategories() {
            return new RegionCategory[]{GLITCHED, MEDIA_BALTOP, MEDIA_OTHER};
        }
    }

    private static class MapDataManager {
        final int GRID_ROWS = 9;
        final int GRID_COLS = 9;

        public Color getCustomContinentColor(int type, AveRegionMap mod) {
            return switch (type) {
                case 0 -> mod.colorEuCentral.get();
                case 1 -> mod.colorEuWest.get();
                case 2 -> mod.colorNaEast.get();
                case 3 -> mod.colorNaWest.get();
                case 4 -> mod.colorAsia.get();
                case 5 -> mod.colorOceania.get();
                default -> Color.WHITE;
            };
        }

        public Color getCustomCategoryColor(RegionCategory cat, AveRegionMap mod) {
            return switch (cat) {
                case GLITCHED -> mod.colorGlitched.get();
                case MEDIA_BALTOP -> mod.colorMediaBaltop.get();
                case MEDIA_OTHER -> mod.colorMediaOther.get();
                default -> mod.colorEmptyRegion.get();
            };
        }

        final String[] CONTINENT_NAMES = {
            "EU Central", "EU West", "NA East", "NA West", "Asia", "Oceania"
        };

        final Map<Integer, RegionInfo> regionMap = new HashMap<>();

        MapDataManager() {
            int[][] layout = {
                {82, 5}, {100, 3}, {101, 3}, {102, 3}, {103, 2}, {104, 2}, {105, 2}, {106, 2}, {91, 2},
                {83, 5}, {44, 3}, {75, 3}, {42, 3}, {41, 2}, {40, 2}, {39, 2}, {38, 2}, {92, 2},
                {84, 5}, {45, 3}, {14, 3}, {13, 3}, {12, 2}, {11, 2}, {10, 2}, {37, 2}, {93, 2},
                {85, 5}, {46, 5}, {74, 5}, {3, 3}, {2, 2}, {1, 2}, {25, 2}, {36, 2}, {94, 2},
                {86, 4}, {47, 4}, {72, 4}, {71, 4}, {5, 2}, {4, 2}, {24, 2}, {35, 2}, {95, 2},
                {87, 4}, {51, 1}, {17, 1}, {9, 0}, {8, 0}, {7, 0}, {23, 0}, {34, 0}, {96, 2},
                {88, 4}, {54, 1}, {18, 1}, {61, 0}, {62, 0}, {21, 0}, {22, 0}, {33, 0}, {97, 0},
                {89, 0}, {26, 1}, {27, 0}, {28, 0}, {29, 0}, {30, 0}, {59, 0}, {32, 0}, {98, 0},
                {90, 0}, {107, 1}, {108, 1}, {109, 1}, {110, 1}, {111, 1}, {112, 1}, {113, 1}, {99, 0}
            };

            for (int i = 0; i < layout.length; i++) {
                int r = i / GRID_COLS;
                int c = i % GRID_COLS;
                int id = layout[i][0];
                int continent = Math.min(layout[i][1], CONTINENT_NAMES.length - 1);
                RegionCategory cat = CATEGORY_OVERRIDES.getOrDefault(id, RegionCategory.NONE);

                regionMap.put(i, new RegionInfo(id, cat, continent, r, c));
            }
        }

        static final Map<Integer, RegionCategory> CATEGORY_OVERRIDES = new HashMap<>();
        static {
            CATEGORY_OVERRIDES.put(89, RegionCategory.GLITCHED);
            CATEGORY_OVERRIDES.put(90, RegionCategory.GLITCHED);
            CATEGORY_OVERRIDES.put(97, RegionCategory.GLITCHED);

            CATEGORY_OVERRIDES.put(4, RegionCategory.MEDIA_BALTOP);
            CATEGORY_OVERRIDES.put(5, RegionCategory.MEDIA_BALTOP);
            CATEGORY_OVERRIDES.put(8, RegionCategory.MEDIA_BALTOP);
            CATEGORY_OVERRIDES.put(30, RegionCategory.MEDIA_BALTOP);

            CATEGORY_OVERRIDES.put(2, RegionCategory.MEDIA_OTHER);
            CATEGORY_OVERRIDES.put(7, RegionCategory.MEDIA_OTHER);
            CATEGORY_OVERRIDES.put(28, RegionCategory.MEDIA_OTHER);
            CATEGORY_OVERRIDES.put(29, RegionCategory.MEDIA_OTHER);
            CATEGORY_OVERRIDES.put(32, RegionCategory.MEDIA_OTHER);
            CATEGORY_OVERRIDES.put(34, RegionCategory.MEDIA_OTHER);
            CATEGORY_OVERRIDES.put(59, RegionCategory.MEDIA_OTHER);
            CATEGORY_OVERRIDES.put(86, RegionCategory.MEDIA_OTHER);
            CATEGORY_OVERRIDES.put(88, RegionCategory.MEDIA_OTHER);
            CATEGORY_OVERRIDES.put(98, RegionCategory.MEDIA_OTHER);
            CATEGORY_OVERRIDES.put(99, RegionCategory.MEDIA_OTHER);
            CATEGORY_OVERRIDES.put(109, RegionCategory.MEDIA_OTHER);
            CATEGORY_OVERRIDES.put(112, RegionCategory.MEDIA_OTHER);
            CATEGORY_OVERRIDES.put(113, RegionCategory.MEDIA_OTHER);
        }

        int getRegionAt(double x, double z, double rSize, double offsetX, double offsetZ) {
            int gX = (int) Math.floor((x + offsetX) / rSize);
            int gZ = (int) Math.floor((z + offsetZ) / rSize);

            if (gX >= 0 && gX < GRID_COLS && gZ >= 0 && gZ < GRID_ROWS) {
                RegionInfo info = regionMap.get(gZ * GRID_COLS + gX);
                return info != null ? info.regionId : -1;
            }
            return -1;
        }

        String getContinentName(double x, double z, double rSize, double offsetX, double offsetZ) {
            int gX = (int) Math.floor((x + offsetX) / rSize);
            int gZ = (int) Math.floor((z + offsetZ) / rSize);

            if (gX >= 0 && gX < GRID_COLS && gZ >= 0 && gZ < GRID_ROWS) {
                RegionInfo info = regionMap.get(gZ * GRID_COLS + gX);
                if (info != null) return CONTINENT_NAMES[info.continentType];
            }
            return "Unknown";
        }
    }

    private static class RegionInfo {
        final int regionId;
        final RegionCategory category;
        final int continentType;
        final int gridRow;
        final int gridCol;

        RegionInfo(int regionId, RegionCategory category, int continentType, int gridRow, int gridCol) {
            this.regionId = regionId;
            this.category = category;
            this.continentType = continentType;
            this.gridRow = gridRow;
            this.gridCol = gridCol;
        }
    }
}
