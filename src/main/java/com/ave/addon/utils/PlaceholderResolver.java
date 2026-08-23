package com.ave.addon.utils;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.world.TickRate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.text.DecimalFormat;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PlaceholderResolver {

    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final long LOGIN_TIME = System.currentTimeMillis();

    // REGEX PATTERNS
    private static final Pattern CONDITIONAL_PATTERN = Pattern.compile("%if:([^?]+)\\?([^:]*):([^%]*)%");
    private static final Pattern FORMATTER_PATTERN = Pattern.compile("%([a-zA-Z0-9_]+):([0-9.#]+)%");
    private static final Pattern ITEM_COUNT_PATTERN = Pattern.compile("%item_count:([a-zA-Z0-9_]+)%");
    private static final Pattern MODULE_STATUS_PATTERN = Pattern.compile("%module:([a-zA-Z0-9_]+)%");

    public static String parse(String text) {
        if (text == null || text.isEmpty()) return "";

        String result = text;

        // 1. Resolve Conditional First (%if:...)
        result = resolveConditionals(result);

        // 2. Resolve Dynamic Base Placeholders (%x%, %health%, dll)
        result = resolveAllBasePlaceholders(result);

        // 3. Resolve Formatters (%key:format%)
        result = resolveFormatters(result);

        return result;
    }

    private static String resolveAllBasePlaceholders(String text) {
        String result = text;

        // --- DYNAMIC PARAMETERIZED PLACEHOLDERS ---
        Matcher itemMatcher = ITEM_COUNT_PATTERN.matcher(result);
        StringBuilder itemBuffer = new StringBuilder();
        while (itemMatcher.find()) {
            String itemName = itemMatcher.group(1).toLowerCase();
            int count = getItemCount(itemName);
            itemMatcher.appendReplacement(itemBuffer, Matcher.quoteReplacement(String.valueOf(count)));
        }
        itemMatcher.appendTail(itemBuffer);
        result = itemBuffer.toString();

        Matcher moduleMatcher = MODULE_STATUS_PATTERN.matcher(result);
        StringBuilder moduleBuffer = new StringBuilder();
        while (moduleMatcher.find()) {
            String moduleName = moduleMatcher.group(1);
            String status = getModuleStatus(moduleName);
            moduleMatcher.appendReplacement(moduleBuffer, Matcher.quoteReplacement(status));
        }
        moduleMatcher.appendTail(moduleBuffer);
        result = moduleBuffer.toString();

        // --- PLAYER, INVENTORY & COMBAT ---
        if (mc.player != null && mc.world != null) {
            ItemStack mainHand = mc.player.getMainHandStack();
            ItemStack offHand = mc.player.getOffHandStack();
            BlockPos pos = mc.player.getBlockPos();
            ChunkPos chunkPos = new ChunkPos(pos);

            int currentLevel = mc.player.experienceLevel;
            float expPercent = mc.player.experienceProgress * 100.0f;
            int totalExp = mc.player.totalExperience;

            result = result.replace("%player%", mc.player.getName().getString())
                .replace("%uuid%", mc.player.getUuidAsString())
                .replace("%gamemode%", getGameModeName())
                .replace("%level%", String.valueOf(currentLevel))
                .replace("%experience%", String.valueOf(totalExp))
                .replace("%experience_percent%", String.format(Locale.ROOT, "%.1f%%", expPercent))
                .replace("%health%", String.valueOf(mc.player.getHealth()))
                .replace("%max_health%", String.valueOf(mc.player.getMaxHealth()))
                .replace("%food%", String.valueOf(mc.player.getHungerManager().getFoodLevel()))
                .replace("%armor%", String.valueOf(mc.player.getArmor()))
                .replace("%totems%", String.valueOf(getItemCount("totem_of_undying")))
                .replace("%selected_slot%", String.valueOf(mc.player.getInventory().getSelectedSlot() + 1))
                .replace("%selected_item%", mainHand.isEmpty() ? "Air" : mainHand.getName().getString())
                .replace("%selected_item_count%", String.valueOf(mainHand.getCount()))
                .replace("%hotbar_item%", mainHand.isEmpty() ? "Air" : mainHand.getName().getString())
                .replace("%offhand%", offHand.isEmpty() ? "Air" : offHand.getName().getString())
                .replace("%offhand_count%", String.valueOf(offHand.getCount()))
                .replace("%free_slots%", String.valueOf(getFreeInventorySlots()));

            // Coords, Chunk & Region
            result = result.replace("%x%", String.valueOf(mc.player.getX()))
                .replace("%y%", String.valueOf(mc.player.getY()))
                .replace("%z%", String.valueOf(mc.player.getZ()))
                .replace("%block_x%", String.valueOf(pos.getX()))
                .replace("%block_y%", String.valueOf(pos.getY()))
                .replace("%block_z%", String.valueOf(pos.getZ()))
                .replace("%chunk_x%", String.valueOf(chunkPos.x))
                .replace("%chunk_z%", String.valueOf(chunkPos.z))
                .replace("%chunk%", chunkPos.x + ", " + chunkPos.z)
                .replace("%region%", (chunkPos.x >> 5) + ", " + (chunkPos.z >> 5))
                .replace("%yaw%", String.valueOf(mc.player.getYaw()))
                .replace("%pitch%", String.valueOf(mc.player.getPitch()))
                .replace("%facing%", mc.player.getHorizontalFacing().asString().toUpperCase())
                .replace("%dimension%", getDimensionName())
                .replace("%biome%", getBiomeName())
                .replace("%light_level%", String.valueOf(mc.world.getLightLevel(pos)));

            // World Environment
            result = result.replace("%world_time%", String.valueOf(mc.world.getTimeOfDay() % 24000))
                .replace("%weather%", getWeatherName())
                .replace("%difficulty%", mc.world.getDifficulty().getName().toUpperCase());

            // Movement & Player States
            double dx = mc.player.getX() - mc.player.lastRenderX;
            double dz = mc.player.getZ() - mc.player.lastRenderZ;
            double speedBps = Math.sqrt(dx * dx + dz * dz) * 20.0;

            result = result.replace("%speed%", String.valueOf(speedBps))
                .replace("%on_ground%", String.valueOf(mc.player.isOnGround()))
                .replace("%fall_distance%", String.valueOf(mc.player.fallDistance))
                .replace("%hurt_time%", String.valueOf(mc.player.hurtTime))
                .replace("%attack_cooldown%", String.format(Locale.ROOT, "%.0f%%", mc.player.getAttackCooldownProgress(0.0f) * 100.0f))
                .replace("%combat%", mc.player.hurtTime > 0 ? "YES" : "NO")
                .replace("%is_sprinting%", String.valueOf(mc.player.isSprinting()))
                .replace("%is_sneaking%", String.valueOf(mc.player.isSneaking()))
                .replace("%is_using_item%", String.valueOf(mc.player.isUsingItem()))
                .replace("%using_item%", mc.player.isUsingItem() ? mc.player.getActiveItem().getName().getString() : "None");

            // Crosshair Target Info
            TargetInfo target = getTargetInfo();
            result = result.replace("%target_entity%", target.name)
                .replace("%target_distance%", target.distance);

            // Nearby Players
            result = result.replace("%nearby_players%", String.valueOf(getNearbyPlayersCount()));

        } else {
            // Fallback Defaults
            result = result.replace("%player%", "Player").replace("%uuid%", "N/A").replace("%gamemode%", "SURVIVAL")
                .replace("%level%", "0").replace("%experience%", "0").replace("%experience_percent%", "0.0%")
                .replace("%health%", "20").replace("%max_health%", "20").replace("%food%", "20").replace("%armor%", "0")
                .replace("%totems%", "0").replace("%free_slots%", "36").replace("%selected_slot%", "1")
                .replace("%selected_item%", "Air").replace("%selected_item_count%", "0").replace("%hotbar_item%", "Air")
                .replace("%offhand%", "Air").replace("%offhand_count%", "0")
                .replace("%x%", "0").replace("%y%", "0").replace("%z%", "0")
                .replace("%block_x%", "0").replace("%block_y%", "0").replace("%block_z%", "0")
                .replace("%chunk_x%", "0").replace("%chunk_z%", "0").replace("%chunk%", "0, 0").replace("%region%", "r.0.0")
                .replace("%yaw%", "0").replace("%pitch%", "0").replace("%facing%", "NORTH")
                .replace("%dimension%", "Overworld").replace("%biome%", "Plains").replace("%light_level%", "15")
                .replace("%world_time%", "0").replace("%weather%", "Clear").replace("%difficulty%", "PEACEFUL")
                .replace("%speed%", "0").replace("%on_ground%", "true").replace("%fall_distance%", "0")
                .replace("%hurt_time%", "0").replace("%attack_cooldown%", "100%").replace("%combat%", "NO")
                .replace("%is_sprinting%", "false").replace("%is_sneaking%", "false")
                .replace("%is_using_item%", "false").replace("%using_item%", "None")
                .replace("%target_entity%", "None").replace("%target_distance%", "0.0")
                .replace("%nearby_players%", "0");
        }

        // --- SYSTEM, PERFORMANCE & NETWORK ---
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        long usedRamMb = memoryBean.getHeapMemoryUsage().getUsed() / (1024 * 1024);
        long totalRamMb = memoryBean.getHeapMemoryUsage().getMax() / (1024 * 1024);
        long ramPercent = totalRamMb > 0 ? (usedRamMb * 100) / totalRamMb : 0;

        result = result.replace("%fps%", String.valueOf(mc.getCurrentFps()))
            .replace("%tps%", getTps())
            .replace("%ping%", getPing())
            .replace("%server_ip%", getServerIp())
            .replace("%server_brand%", getServerBrand())
            .replace("%online_players%", getOnlinePlayers())
            .replace("%enabled_modules%", String.valueOf(getEnabledModulesCount()))
            .replace("%ram_used%", usedRamMb + " MB")
            .replace("%ram_total%", totalRamMb + " MB")
            .replace("%ram_percent%", ramPercent + "%")
            .replace("%session_time%", getSessionTime());

        return result;
    }

    // --- FORMATTER ENGINE (%key:format%) ---
    private static String resolveFormatters(String input) {
        Matcher matcher = FORMATTER_PATTERN.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String valStr = matcher.group(1);
            String patternStr = matcher.group(2);
            try {
                double doubleVal = Double.parseDouble(valStr);
                DecimalFormat df = new DecimalFormat(patternStr);
                matcher.appendReplacement(sb, Matcher.quoteReplacement(df.format(doubleVal)));
            } catch (Exception e) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    // --- CONDITIONAL ENGINE (%if:expression?true_val:false_val%) ---
    private static String resolveConditionals(String input) {
        Matcher matcher = CONDITIONAL_PATTERN.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String expr = matcher.group(1).trim();
            String trueVal = matcher.group(2);
            String falseVal = matcher.group(3);

            boolean condition = evaluateExpression(expr);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(condition ? trueVal : falseVal));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static boolean evaluateExpression(String expr) {
        try {
            if (expr.contains("==")) {
                String[] parts = expr.split("==");
                return parts[0].trim().equalsIgnoreCase(parts[1].trim());
            } else if (expr.contains("!=")) {
                String[] parts = expr.split("!=");
                return !parts[0].trim().equalsIgnoreCase(parts[1].trim());
            } else if (expr.contains("<=")) {
                String[] parts = expr.split("<=");
                return Double.parseDouble(parts[0].trim()) <= Double.parseDouble(parts[1].trim());
            } else if (expr.contains(">=")) {
                String[] parts = expr.split(">=");
                return Double.parseDouble(parts[0].trim()) >= Double.parseDouble(parts[1].trim());
            } else if (expr.contains("<")) {
                String[] parts = expr.split("<");
                return Double.parseDouble(parts[0].trim()) < Double.parseDouble(parts[1].trim());
            } else if (expr.contains(">")) {
                String[] parts = expr.split(">");
                return Double.parseDouble(parts[0].trim()) > Double.parseDouble(parts[1].trim());
            }
        } catch (Exception ignored) {}
        return false;
    }

    // --- HELPER UTILITIES ---
    private static int getItemCount(String itemId) {
        if (mc.player == null) return 0;

        Identifier id = Identifier.tryParse(itemId.contains(":") ? itemId : "minecraft:" + itemId);
        if (id == null || !Registries.ITEM.containsId(id)) return 0;

        Item targetItem = Registries.ITEM.get(id);
        if (targetItem == Items.AIR) return 0;

        int count = 0;
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.getItem() == targetItem) count += stack.getCount();
        }
        return count;
    }

    private static int getFreeInventorySlots() {
        if (mc.player == null) return 0;
        int free = 0;
        for (int i = 0; i < 36; i++) {
            if (mc.player.getInventory().getStack(i).isEmpty()) free++;
        }
        return free;
    }

    private static String getModuleStatus(String moduleName) {
        if (moduleName == null || moduleName.isEmpty()) return "N/A";
        String normalizedQuery = normalizeModuleName(moduleName);

        for (Module m : Modules.get().getAll()) {
            if (normalizeModuleName(m.name).equals(normalizedQuery) || normalizeModuleName(m.title).equals(normalizedQuery)) {
                return m.isActive() ? "ON" : "OFF";
            }
        }
        return "N/A";
    }

    private static String normalizeModuleName(String name) {
        if (name == null) return "";
        return name.toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("^-+|-+$", "");
    }

    private static String getDimensionName() {
        if (mc.world == null) return "Unknown";
        String id = mc.world.getRegistryKey().getValue().getPath();
        if (id.contains("nether")) return "Nether";
        if (id.contains("end")) return "The End";
        return "Overworld";
    }

    private static String getBiomeName() {
        if (mc.world == null || mc.player == null) return "Unknown";
        return mc.world.getBiome(mc.player.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("Unknown");
    }

    private static String getGameModeName() {
        if (mc.interactionManager == null || mc.interactionManager.getCurrentGameMode() == null) return "UNKNOWN";
        return mc.interactionManager.getCurrentGameMode().name();
    }

    private static String getWeatherName() {
        if (mc.world == null) return "Clear";
        if (mc.world.isThundering()) return "Thunder";
        if (mc.world.isRaining()) return "Rain";
        return "Clear";
    }

    private static TargetInfo getTargetInfo() {
        if (mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.ENTITY) {
            Entity entity = ((EntityHitResult) mc.crosshairTarget).getEntity();
            double distance = mc.player != null ? mc.player.distanceTo(entity) : 0.0;
            return new TargetInfo(entity.getName().getString(), String.format(Locale.ROOT, "%.1f", distance));
        }
        return new TargetInfo("None", "0.0");
    }

    private static int getNearbyPlayersCount() {
        if (mc.world == null || mc.player == null) return 0;
        int count = 0;
        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player != mc.player && player.distanceTo(mc.player) <= 64.0) {
                count++;
            }
        }
        return count;
    }

    private static String getTps() {
        return String.format(Locale.ROOT, "%.1f", TickRate.INSTANCE.getTickRate());
    }

    private static String getPing() {
        if (mc.getNetworkHandler() != null && mc.player != null) {
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) return entry.getLatency() + "ms";
        }
        return "0ms";
    }

    private static String getServerIp() {
        if (mc.getCurrentServerEntry() != null) return mc.getCurrentServerEntry().address;
        return mc.isInSingleplayer() ? "Singleplayer" : "Disconnected";
    }

    private static String getServerBrand() {
        if (mc.getNetworkHandler() != null && mc.getNetworkHandler().getBrand() != null) {
            return mc.getNetworkHandler().getBrand();
        }
        return "Vanilla";
    }

    private static String getOnlinePlayers() {
        if (mc.getNetworkHandler() != null) return String.valueOf(mc.getNetworkHandler().getPlayerList().size());
        return "1";
    }

    private static int getEnabledModulesCount() {
        int count = 0;
        for (Module m : Modules.get().getAll()) {
            if (m.isActive()) count++;
        }
        return count;
    }

    private static String getSessionTime() {
        long durationMs = System.currentTimeMillis() - LOGIN_TIME;
        long minutes = (durationMs / 1000) / 60;
        long hours = minutes / 60;
        if (hours > 0) return hours + "h " + (minutes % 60) + "m";
        return minutes + "m";
    }

    private record TargetInfo(String name, String distance) {}
}
