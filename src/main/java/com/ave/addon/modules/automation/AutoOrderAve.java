package com.ave.addon.modules.automation;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

@SuppressWarnings({"unused"})
public class AutoOrderAve extends Module {

    // --- SETTING GROUPS ---
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgDelays = settings.createGroup("Delay Settings");
    private final SettingGroup sgPutItem = settings.createGroup("Put Item Settings");

    // ENUMS
    public enum PutItemMode {
        Instant,
        Delay
    }

    // --- 1. GENERAL SETTINGS ---
    public final Setting<Boolean> enableButtonGui = sgGeneral.add(new BoolSetting.Builder()
        .name("enable-gui-button")
        .description("Adds Auto Order toggle button to the container GUI.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> chatFeedback = sgGeneral.add(new BoolSetting.Builder()
        .name("chat-feedback")
        .description("Displays step progress and warning notifications in chat.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Item> confirmButton = sgGeneral.add(new ItemSetting.Builder()
        .name("confirm-button")
        .description("Item trigger used as the Confirm button in the Order GUI.")
        .defaultValue(Items.LIME_STAINED_GLASS_PANE)
        .build()
    );

    // --- 2. DELAY SETTINGS ---
    private final Setting<Integer> delay = sgDelays.add(new IntSetting.Builder()
        .name("general-delay")
        .description("General execution delay in ticks.")
        .defaultValue(10)
        .min(1)
        .max(6767)
        .sliderMin(1)
        .sliderMax(100)
        .build()
    );

    private final Setting<Integer> closeGuiDelay = sgDelays.add(new IntSetting.Builder()
        .name("close-gui-delay")
        .description("Delay in ticks before closing GUI (pressing ESC) after putting items.")
        .defaultValue(1)
        .min(1)
        .max(6767)
        .sliderMin(1)
        .sliderMax(100)
        .build()
    );

    private final Setting<Integer> confirmDelay = sgDelays.add(new IntSetting.Builder()
        .name("confirm-delay")
        .description("Small delay in ticks right before clicking the confirm button.")
        .defaultValue(5)
        .min(1)
        .max(6767)
        .sliderMin(1)
        .sliderMax(100)
        .build()
    );

    private final Setting<Integer> confirmTimeout = sgDelays.add(new IntSetting.Builder()
        .name("confirm-timeout")
        .description("Timeout in ticks to wait for new GUI after clicking confirm before auto-disabling.")
        .defaultValue(20)
        .min(5)
        .max(6767)
        .sliderMin(5)
        .sliderMax(100)
        .build()
    );

    private final Setting<Integer> repeatDelay = sgDelays.add(new IntSetting.Builder()
        .name("repeat-delay")
        .description("Delay in ticks before starting the loop again after detecting new GUI.")
        .defaultValue(1)
        .min(1)
        .max(6767)
        .sliderMin(1)
        .sliderMax(100)
        .build()
    );

    // --- 3. PUT ITEM SETTINGS ---
    private final Setting<Item> putItem = sgPutItem.add(new ItemSetting.Builder()
        .name("put-item")
        .description("Item to transfer from player inventory into server GUI (Select Air to disable).")
        .defaultValue(Items.AIR)
        .build()
    );

    private final Setting<PutItemMode> putItemMode = sgPutItem.add(new EnumSetting.Builder<PutItemMode>()
        .name("put-item-mode")
        .description("Choose whether transferring items is instant or uses delay between clicks.")
        .defaultValue(PutItemMode.Instant)
        .visible(() -> putItem.get() != Items.AIR)
        .build()
    );

    private final Setting<Integer> delayPutItem = sgPutItem.add(new IntSetting.Builder()
        .name("delay-put-item")
        .description("Delay in ticks per item transfer when using Delay mode.")
        .defaultValue(1)
        .min(1)
        .max(6767)
        .sliderMin(1)
        .sliderMax(100)
        .visible(() -> putItem.get() != Items.AIR && putItemMode.get() == PutItemMode.Delay)
        .build()
    );

    // State Machine Tracking
    private boolean isProcessRunning = false;
    private int tickTimer = 0;
    private int stateStep = 0; // 0: Put Item, 1: Close GUI (ESC), 2: Pre-Confirm Delay & Click Confirm, 3: Wait Next GUI & Timeout
    private int lastSyncId = -1;

    public AutoOrderAve(Category category) {
        super(category, "auto-order-ave", "Automates bulk item transfers and GUI order confirmations.");
    }

    @Override
    public void onDeactivate() {
        stopProcess();
    }

    public boolean isProcessRunning() {
        return isProcessRunning;
    }

    // Realtime Status getter untuk tombol GUI interaktif & indikator live
    public String getRealtimeStatus() {
        if (!isProcessRunning) return "OFF (Idle)";
        return switch (stateStep) {
            case 0 -> "Active: Transferring Items";
            case 1 -> "Active: Closing GUI";
            case 2 -> "Active: Confirming Order";
            case 3 -> "Active: Waiting Next GUI";
            default -> "Active (Running)";
        };
    }

    private void sendLogInfo(String message) {
        if (chatFeedback.get()) {
            info(message);
        }
    }

    private void sendLogWarning(String message) {
        if (chatFeedback.get()) {
            warning(message);
        }
    }

    public void toggleProcess() {
        if (isProcessRunning) {
            stopProcess();
            sendLogInfo("Auto Order toggled: OFF");
        } else {
            if (mc.currentScreen == null) {
                sendLogWarning("Buka Order GUI terlebih dahulu!");
                return;
            }
            startProcess();
            sendLogInfo("Auto Order toggled: ON");
        }
    }

    private void startProcess() {
        isProcessRunning = true;
        stateStep = 0;
        tickTimer = 0;
        if (mc.currentScreen instanceof HandledScreen<?> screen) {
            lastSyncId = screen.getScreenHandler().syncId;
        }
    }

    public void stopProcess() {
        isProcessRunning = false;
        stateStep = 0;
        tickTimer = 0;
        lastSyncId = -1;
    }

    private boolean hasGuiChanged() {
        if (!(mc.currentScreen instanceof HandledScreen<?> screen)) return false;
        int currentSyncId = screen.getScreenHandler().syncId;
        if (currentSyncId != lastSyncId) {
            lastSyncId = currentSyncId;
            return true;
        }
        return false;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (!isProcessRunning) return;

        // Safety check jika GUI ditutup secara manual di luar tahap transisi
        if (mc.currentScreen == null && stateStep != 1 && stateStep != 2) {
            sendLogWarning("GUI ditutup secara manual. Auto Order di-OFF kan.");
            stopProcess();
            return;
        }

        tickTimer++;

        switch (stateStep) {
            case 0 -> {
                // STEP 0: Pindahkan item ke GUI server
                Item targetPut = putItem.get();
                if (targetPut != Items.AIR) {
                    if (putItemMode.get() == PutItemMode.Delay) {
                        if (tickTimer < delayPutItem.get()) return;

                        boolean moved = transferSingleStack(targetPut);
                        if (moved) {
                            tickTimer = 0;
                            return;
                        }
                    } else {
                        transferAllStacksInstant(targetPut);
                    }
                }

                // Cek custom delay sebelum menutup GUI
                if (tickTimer < closeGuiDelay.get()) return;

                sendLogInfo("GUI terisi penuh / Item selesai dipindahkan. Menutup GUI...");
                tickTimer = 0;
                stateStep = 1;
            }

            case 1 -> {
                // STEP 1: Menutup GUI (ESC)
                if (mc.player != null && mc.currentScreen != null) {
                    mc.player.closeHandledScreen();
                    sendLogInfo("Step 1: Menutup GUI (ESC).");
                }
                tickTimer = 0;
                stateStep = 2;
            }

            case 2 -> {
                // STEP 2: Pre-Confirm Delay -> Cari & Klik Confirm Button
                int totalConfirmDelay = delay.get() + confirmDelay.get();
                if (tickTimer < totalConfirmDelay) return;

                Item confirmTarget = confirmButton.get();
                if (confirmTarget != null && clickSlotWithItem(confirmTarget)) {
                    sendLogInfo("Step 2: Tombol Confirm dipencet! Menunggu GUI baru...");

                    if (mc.currentScreen instanceof HandledScreen<?> screen) {
                        lastSyncId = screen.getScreenHandler().syncId;
                    }

                    tickTimer = 0;
                    stateStep = 3;
                }
            }

            case 3 -> {
                // STEP 3: Tunggu GUI Baru / Safety Timeout
                if (hasGuiChanged()) {
                    if (tickTimer < repeatDelay.get()) return;

                    sendLogInfo("Step 3: GUI baru terdeteksi! Mengulangi proses...");
                    tickTimer = 0;
                    stateStep = 0;
                    return;
                }

                // SAFETY TIMEOUT CUSTOM: Jika tidak ada GUI baru setelah mencapai limit confirmTimeout
                if (tickTimer >= confirmTimeout.get()) {
                    sendLogWarning("GUI baru tidak muncul dalam " + confirmTimeout.get() + " tick! Auto Order di-OFF kan.");
                    stopProcess();
                }
            }
        }
    }

    private void transferAllStacksInstant(Item targetItem) {
        if (mc.interactionManager == null || mc.player == null) return;
        if (!(mc.currentScreen instanceof HandledScreen<?> screen)) return;
        ScreenHandler handler = screen.getScreenHandler();
        int containerSlots = handler.slots.size() - 36;

        for (int i = containerSlots; i < handler.slots.size(); i++) {
            if (!hasSpaceInContainer(handler, containerSlots, targetItem)) break;

            Slot slot = handler.getSlot(i);
            ItemStack stack = slot.getStack();

            if (!stack.isEmpty() && stack.isOf(targetItem)) {
                mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.QUICK_MOVE, mc.player);
            }
        }
    }

    private boolean transferSingleStack(Item targetItem) {
        if (mc.interactionManager == null || mc.player == null) return false;
        if (!(mc.currentScreen instanceof HandledScreen<?> screen)) return false;
        ScreenHandler handler = screen.getScreenHandler();
        int containerSlots = handler.slots.size() - 36;

        if (!hasSpaceInContainer(handler, containerSlots, targetItem)) return false;

        for (int i = containerSlots; i < handler.slots.size(); i++) {
            Slot slot = handler.getSlot(i);
            ItemStack stack = slot.getStack();

            if (!stack.isEmpty() && stack.isOf(targetItem)) {
                mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.QUICK_MOVE, mc.player);
                return true;
            }
        }
        return false;
    }

    private boolean hasSpaceInContainer(ScreenHandler handler, int containerSlots, Item targetItem) {
        for (int i = 0; i < containerSlots; i++) {
            ItemStack stack = handler.getSlot(i).getStack();
            if (stack.isEmpty() || (stack.isOf(targetItem) && stack.getCount() < stack.getMaxCount())) {
                return true;
            }
        }
        return false;
    }

    private boolean clickSlotWithItem(Item targetItem) {
        if (mc.interactionManager == null || mc.player == null) return false;
        if (!(mc.currentScreen instanceof HandledScreen<?> screen)) return false;
        ScreenHandler handler = screen.getScreenHandler();

        for (int i = 0; i < handler.slots.size(); i++) {
            ItemStack stack = handler.getSlot(i).getStack();
            if (!stack.isEmpty() && stack.isOf(targetItem)) {
                mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.PICKUP, mc.player);
                return true;
            }
        }
        return false;
    }
}
