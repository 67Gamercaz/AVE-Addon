package com.ave.addon.modules.automation;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

@SuppressWarnings({"unused"})
public class AveDropItemSpawner extends Module {

    // --- SETTING GROUPS ---
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    // --- CONFIGURATIONS ---
    public final Setting<Boolean> enableButtonGui = sgGeneral.add(new BoolSetting.Builder()
        .name("enable-gui-button")
        .description("Adds Container Clicker toggle button to container GUIs.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Item> targetItemSetting = sgGeneral.add(new ItemSetting.Builder()
        .name("target-item")
        .description("The specific item (e.g., Dispenser) to click/interact with inside the container.")
        .defaultValue(Items.DISPENSER)
        .build()
    );

    private final Setting<Integer> maxActionCount = sgGeneral.add(new IntSetting.Builder()
        .name("max-action-count")
        .description("Maximum total container clicks before stopping.")
        .defaultValue(10)
        .min(1)
        .max(100)
        .sliderMin(1)
        .sliderMax(100)
        .build()
    );

    private final Setting<Integer> actionDelay = sgGeneral.add(new IntSetting.Builder()
        .name("action-delay")
        .description("Delay in ticks between each container click action.")
        .defaultValue(10)
        .min(1)
        .max(100)
        .sliderMin(1)
        .sliderMax(20)
        .build()
    );

    // Internal State Tracker
    private boolean isDroppingActive = false;
    private int timer = 0;
    private int processedCount = 0;

    public AveDropItemSpawner(Category category) {
        super(category, "ave-drop-item-spawner", "Automatically clicks specified items (like Dispensers) inside open container GUIs.");
    }

    @Override
    public void onActivate() {
        stopDropping();
    }

    @Override
    public void onDeactivate() {
        stopDropping();
    }

    // Method yang dipanggil oleh HandledScreenMixin.java
    public boolean isDroppingActive() {
        return isDroppingActive;
    }

    public void toggleDropping() {
        if (isDroppingActive) {
            stopDropping();
            info("Container Clicker toggled: OFF");
        } else {
            startDropping();
            info("Container Clicker toggled: ON");
        }
    }

    private void startDropping() {
        isDroppingActive = true;
        timer = 0;
        processedCount = 0;
    }

    public void stopDropping() {
        isDroppingActive = false;
        timer = 0;
        processedCount = 0;
    }

    // Realtime status getter untuk indikator live / teks button
    public String getRealtimeStatus() {
        if (!isDroppingActive) return "OFF (Idle)";
        return "Active (" + processedCount + "/" + maxActionCount.get() + ")";
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (!isDroppingActive) return;
        if (mc.player == null || mc.interactionManager == null) {
            stopDropping();
            return;
        }

        // Cek jika batas aksi tercapai
        if (processedCount >= maxActionCount.get()) {
            info("Reached limit (" + maxActionCount.get() + "). Stopping automatically.");
            stopDropping();
            return;
        }

        // Delay ticks check
        timer++;
        if (timer < actionDelay.get()) return;
        timer = 0;

        Item targetItem = targetItemSetting.get();
        if (targetItem == Items.AIR) return;

        var syncHandler = mc.player.currentScreenHandler;
        if (syncHandler == null || syncHandler == mc.player.playerScreenHandler) {
            return;
        }

        boolean foundAndClicked = false;

        // Loop mencari item target di dalam container (atau seluruh slot handler aktif)
        for (int slotIndex = 0; slotIndex < syncHandler.slots.size(); slotIndex++) {
            ItemStack stack = syncHandler.getSlot(slotIndex).getStack();

            if (!stack.isEmpty() && stack.isOf(targetItem)) {
                // Menggunakan SlotActionType.PICKUP (Klik biasa/Pick up item seperti klik manual pakai mouse)
                mc.interactionManager.clickSlot(
                    syncHandler.syncId,
                    slotIndex,
                    0, // 0 = Left click
                    SlotActionType.PICKUP,
                    mc.player
                );

                processedCount++;
                foundAndClicked = true;
                info("Clicked " + targetItem.getName().getString() + " at slot " + slotIndex + " (" + processedCount + "/" + maxActionCount.get() + ")");
                break;
            }
        }

        if (!foundAndClicked) {
            info("No more " + targetItem.getName().getString() + " found in container. Stopping...");
            stopDropping();
        }
    }
}
