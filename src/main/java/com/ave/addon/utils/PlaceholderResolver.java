package com.ave.addon.utils;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.text.DecimalFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PlaceholderResolver {

    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final long LOGIN_TIME = System.currentTimeMillis();

    // REGEX PATTERNS (FIXED: Duplicate '_' inside character class [a-zA-Z0-9_])
    private static final Pattern CONDITIONAL_PATTERN = Pattern.compile("%if:([^?]+)\\?([^:]*):([^%]*)%");
    private static final Pattern FORMATTER_PATTERN = Pattern.compile("%([a-zA-Z0-9_]+):([0-9.#]+)%");
    private static final Pattern ITEM_COUNT_PATTERN = Pattern.compile("%item_count:([a-zA-Z0-9_]+)%");
    private static final Pattern MODULE_STATUS_PATTERN = Pattern.compile("%module:([a-zA-Z0-9_]+)%");

    public static String parse(String text) {
        if (text == null || text.isEmpty()) return "";

        String result = text;

        // 1. RESOLVE BASE PLACEHOLDERS
        result = resolveAllBasePlaceholders(result);

        // 2. RESOLVE FORMATTERS (%health:0%, %speed:0.00%, %x:0%, dll)
        result = resolveFormatters(result);

        // 3. RESOLVE CONDITIONALS (%if:%health%<10?LOW:NORMAL%, %if:%module:Freecam%==ON?🟢:🔴%)
        result = resolveConditionals(result);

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

        // --- PLAYER & INVENTORY ---
        if (mc.player != null && mc.world != null) {
            ItemStack mainHand = mc.player.getMainHandStack();
            ItemStack offHand = mc.player.getOffHandStack();

            result = result.replace("%player%", mc.player.getName().getString())
                .replace("%health%", String.valueOf(mc.player.getHealth()))
                .replace("%max_health%", String.valueOf(mc.player.getMaxHealth()))
                .replace("%food%", String.valueOf(mc.player.getHungerManager().getFoodLevel()))
                .replace("%armor%", String.valueOf(mc.player.getArmor()))
                .replace("%totems%", String.valueOf(getItemCount("totem_of_undying")))
                .replace("%selected_slot%", String.valueOf(mc.player.getInventory().getSelectedSlot() + 1))
                .replace("%selected_item%", mainHand.isEmpty() ? "Air" : mainHand.getName().getString())
                .replace("%selected_item_count%", String.valueOf(mainHand.getCount()))
                .replace("%offhand%", offHand.isEmpty() ? "Air" : offHand.getName().getString())
                .replace("%free_slots%", String.valueOf(getFreeInventorySlots()));

            // Coords, World & Rotation
            result = result.replace("%x%", String.valueOf(mc.player.getX()))
                .replace("%y%", String.valueOf(mc.player.getY()))
                .replace("%z%", String.valueOf(mc.player.getZ()))
                .replace("%yaw%", String.valueOf(mc.player.getYaw()))
                .replace("%pitch%", String.valueOf(mc.player.getPitch()))
                .replace("%facing%", mc.player.getHorizontalFacing().asString().toUpperCase())
                .replace("%dimension%", getDimensionName())
                .replace("%biome%", getBiomeName())
                .replace("%light_level%", String.valueOf(mc.world.getLightLevel(mc.player.getBlockPos())));

            // Movement & Combat (FIXED 1.21.11 Yarn: lastRenderX & lastRenderZ)
            double dx = mc.player.getX() - mc.player.lastRenderX;
            double dz = mc.player.getZ() - mc.player.lastRenderZ;
            double speedBps = Math.sqrt(dx * dx + dz * dz) * 20.0;

            result = result.replace("%speed%", String.valueOf(speedBps))
                .replace("%on_ground%", String.valueOf(mc.player.isOnGround()))
                .replace("%fall_distance%", String.valueOf(mc.player.fallDistance))
                .replace("%hurt_time%", String.valueOf(mc.player.hurtTime))
                .replace("%attack_cooldown%", String.format("%.0f%%", mc.player.getAttackCooldownProgress(0.0f) * 100.0f))
                .replace("%combat%", mc.player.hurtTime > 0 ? "YES" : "NO");
        } else {
            result = result.replace("%player%", "Player")
                .replace("%health%", "20").replace("%max_health%", "20")
                .replace("%food%", "20").replace("%armor%", "0")
                .replace("%totems%", "0").replace("%free_slots%", "36")
                .replace("%selected_slot%", "1").replace("%selected_item%", "Air")
                .replace("%selected_item_count%", "0").replace("%offhand%", "Air")
                .replace("%x%", "0").replace("%y%", "0").replace("%z%", "0")
                .replace("%yaw%", "0").replace("%pitch%", "0").replace("%facing%", "NORTH")
                .replace("%dimension%", "Overworld").replace("%biome%", "Plains").replace("%light_level%", "15")
                .replace("%speed%", "0").replace("%on_ground%", "true").replace("%fall_distance%", "0")
                .replace("%hurt_time%", "0").replace("%attack_cooldown%", "100%").replace("%combat%", "NO");
        }

        // --- SYSTEM, PERFORMANCE & NETWORK ---
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        long usedRamMb = memoryBean.getHeapMemoryUsage().getUsed() / (1024 * 1024);
        long totalRamMb = memoryBean.getHeapMemoryUsage().getMax() / (1024 * 1024);
        long ramPercent = totalRamMb > 0 ? (usedRamMb * 100) / totalRamMb : 0;

        result = result.replace("%fps%", String.valueOf(mc.getCurrentFps()))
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
        if (id == null) return 0;

        // Validasi keberadaan ID di registri tanpa memicu fallback ke Items.AIR
        if (!Registries.ITEM.containsId(id)) return 0;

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

        // Ubah input query dari placeholder: ubah spasi/simbol non-alphanumeric jadi '-' dan lowercase
        String normalizedQuery = normalizeModuleName(moduleName);

        for (Module m : Modules.get().getAll()) {
            // Normalisasi m.name dan m.title bawaan Meteor Client
            String normalizedName = normalizeModuleName(m.name);
            String normalizedTitle = normalizeModuleName(m.title);

            if (normalizedName.equals(normalizedQuery) || normalizedTitle.equals(normalizedQuery)) {
                return m.isActive() ? "ON" : "OFF";
            }
        }
        return "N/A";
    }

    /**
     * Helper method untuk mengubah nama modul menjadi format seragam (Kebab-Case):
     * Contoh: "Freecam Plus" / "Freecam+" -> "freecam-plus"
     */
    private static String normalizeModuleName(String name) {
        if (name == null) return "";
        return name.toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "-") // Ganti simbol dan spasi dengan '-'
            .replaceAll("^-+|-+$", "");    // Buang tanda '-' di awal atau akhir jika ada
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
}
