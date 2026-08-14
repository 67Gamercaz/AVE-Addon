package com.ave.addon.modules;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;

import java.util.Random;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AutoCraftBoneMealModule extends Module {
    public enum Mode {
        BONE_TO_BONEMEAL("Bone -> Bone Meal"),
        BONEMEAL_TO_BONEBLOCK("Bone Meal -> Bone Block"),
        BOTH("Both (Automatic)");

        private final String name;
        Mode(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Mode> craftMode = sgGeneral.add(new EnumSetting.Builder<Mode>()
        .name("craft-mode")
        .description("Choose which crafting conversion mode to perform.")
        .defaultValue(Mode.BOTH)
        .build()
    );

    private final Setting<Boolean> delayRandom = sgGeneral.add(new BoolSetting.Builder()
        .name("delay-random")
        .description("Applies a random delay between 1s and 10s for crafting actions.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> delayDuration = sgGeneral.add(new DoubleSetting.Builder()
        .name("delay-duration")
        .description("Delay duration in seconds before crafting (0.001s min).")
        .defaultValue(1.000)
        .min(0.001)
        .max(Double.MAX_VALUE)
        .sliderMin(0.001)
        .sliderMax(50.0)
        .decimalPlaces(3)
        .visible(() -> !delayRandom.get())
        .build()
    );

    private final Setting<Boolean> autoDropCraft = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-drop-craft")
        .description("Automatically drops the crafted item directly to the ground.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> sendStatusChat = sgGeneral.add(new BoolSetting.Builder()
        .name("send-status-chat")
        .description("Sends status and warning messages in chat.")
        .defaultValue(true)
        .build()
    );

    private final Random random = new Random();
    private int timerTicks = 0;
    private int targetDelayTicks = 0;
    private int noMaterialTicks = 0;
    private int guiCloseCount = 0;
    private int guiCooldownTicks = 0;
    private boolean wasInInventoryScreen = false;

    public AutoCraftBoneMealModule(Category category) {
        super(category, "auto-craft-bone-meal", "Automatically crafts Bone, Bone Meal, or Bone Blocks dynamically.");
    }

    @Override
    public void onActivate() {
        AutoCraftBoneBlockModule boneBlockModule = Modules.get().get(AutoCraftBoneBlockModule.class);
        if (boneBlockModule != null && boneBlockModule.isActive()) {
            warning("Cannot enable AutoCraftBoneMeal while AutoCraftBoneBlock is active!");
            toggle();
            return;
        }

        timerTicks = 0;
        noMaterialTicks = 0;
        guiCloseCount = 0;
        guiCooldownTicks = 0;
        wasInInventoryScreen = false;
        resetTimer();

        info("AutoCraft active Mode: " + craftMode.get());
    }

    private void resetTimer() {
        if (delayRandom.get()) {
            int seconds = random.nextInt(10) + 1;
            targetDelayTicks = seconds * 20;
        } else {
            targetDelayTicks = (int) Math.max(1, Math.round(delayDuration.get() * 20.0));
        }
        timerTicks = 0;
    }

    private void sendStatus(String message, boolean isWarning) {
        if (!sendStatusChat.get()) return;
        if (isWarning) warning(message);
        else info(message);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null) return;

        PlayerScreenHandler handler = mc.player.playerScreenHandler;

        // Anti-Stuck Cursor Handling (Lags / Desync protection)
        if (!handler.getCursorStack().isEmpty()) {
            clearCursorToGround(handler);
            return;
        }

        // Material Depletion Safety Protocol
        if (!hasValidRecipeMaterials(handler)) {
            if (hasItemInGridOrOutput(handler, 5)) {
                flushOutputAndGrid(handler, 5);
                noMaterialTicks = 0;
                return;
            }

            noMaterialTicks++;
            if (noMaterialTicks % 20 == 0) {
                sendStatus("No valid materials found. Disabling in " + (5 - (noMaterialTicks / 20)) + "s...", false);
            }

            if (noMaterialTicks >= 100) {
                sendStatus("Out of materials for 5 seconds! Disabling module...", true);
                toggle();
                return;
            }
            return;
        } else {
            noMaterialTicks = 0;
        }

        // Safety Protocol: Inventory GUI unexpected closure
        boolean currentIsInventoryScreen = mc.currentScreen instanceof InventoryScreen;
        if (wasInInventoryScreen && !currentIsInventoryScreen) {
            guiCloseCount++;
            sendStatus("Inventory closed unexpectedly (" + guiCloseCount + "/4).", true);

            if (guiCloseCount >= 4) {
                sendStatus("Inventory closed 4 times unexpectedly! Disabling module...", true);
                toggle();
                return;
            }
        }
        wasInInventoryScreen = currentIsInventoryScreen;

        // Auto Open Inventory Screen
        if (!currentIsInventoryScreen) {
            if (mc.currentScreen == null) {
                mc.setScreen(new InventoryScreen(mc.player));
            }
            guiCooldownTicks = 20;
            return;
        }

        if (guiCooldownTicks > 0) {
            guiCooldownTicks--;
            return;
        }

        timerTicks++;
        if (timerTicks < targetDelayTicks) return;

        if (processCrafting(handler)) {
            guiCloseCount = 0;
        }

        resetTimer();
    }

    /**
     * Solusi jika item tersangkut di kursor akibat delay/lag server:
     * Arahkan kamera ke kaki, drop item (-999 / outside GUI click), lalu kembalikan sudut pandang.
     */
    private void clearCursorToGround(PlayerScreenHandler handler) {
        if (mc.interactionManager == null || mc.player == null) return;

        float originalYaw = mc.player.getYaw();
        float originalPitch = mc.player.getPitch();

        // Arahkan pandangan tepat ke bawah (kaki)
        mc.player.setPitch(90.0f);

        // Klik slot -999 (di luar GUI) untuk melempar item dari cursor ke tanah
        mc.interactionManager.clickSlot(handler.syncId, -999, 0, SlotActionType.PICKUP, mc.player);
        sendStatus("Cursor item stuck detected! Dropped cursor item to ground at feet.", true);

        // Kembalikan rotasi pandangan player
        mc.player.setYaw(originalYaw);
        mc.player.setPitch(originalPitch);
    }

    private boolean processCrafting(PlayerScreenHandler handler) {
        Mode mode = craftMode.get();
        boolean isBoneMealRecipe = false;

        if (mode == Mode.BONE_TO_BONEMEAL || (mode == Mode.BOTH && hasItem(handler, Items.BONE))) {
            isBoneMealRecipe = true;
            if (!setupBoneMealRecipe(handler)) return false;
        } else if (mode == Mode.BONEMEAL_TO_BONEBLOCK || (mode == Mode.BOTH && hasItem(handler, Items.BONE_MEAL))) {
            if (!setupBoneBlockRecipe(handler)) return false;
        } else {
            return false;
        }

        ItemStack outputStack = handler.getSlot(0).getStack();
        if (outputStack.isEmpty()) return false;

        Item expectedItem = isBoneMealRecipe ? Items.BONE_MEAL : Items.BONE_BLOCK;
        if (outputStack.getItem() != expectedItem) {
            sendStatus("Safety Triggered: Output mismatch! Pulling back items...", true);
            flushOutputAndGrid(handler, 5);
            return false;
        }

        if (autoDropCraft.get()) {
            dropOutputToGround(handler);
            sendStatus("Crafted " + expectedItem.getName().getString() + " -> Dropped to ground.", false);
        } else {
            if (mc.player.getInventory().getEmptySlot() == -1) {
                sendStatus("Inventory full! Disabling module.", true);
                toggle();
                return false;
            }

            if (mc.interactionManager != null) {
                mc.interactionManager.clickSlot(handler.syncId, 0, 0, SlotActionType.QUICK_MOVE, mc.player);
                sendStatus("Crafted " + expectedItem.getName().getString() + " -> Moved to inventory.", false);
            }
        }
        return true;
    }

    private boolean setupBoneMealRecipe(PlayerScreenHandler handler) {
        if (mc.interactionManager == null) return false;
        if (handler.getSlot(1).getStack().getItem() == Items.BONE) return true;

        for (int i = 9; i < 45; i++) {
            if (handler.getSlot(i).getStack().getItem() == Items.BONE) {
                mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.PICKUP, mc.player);
                mc.interactionManager.clickSlot(handler.syncId, 1, 0, SlotActionType.PICKUP, mc.player);

                if (!handler.getCursorStack().isEmpty()) {
                    mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.PICKUP, mc.player);
                }
                return true;
            }
        }
        return false;
    }

    private boolean setupBoneBlockRecipe(PlayerScreenHandler handler) {
        if (mc.interactionManager == null) return false;

        // Isikan ke 4 Slot Crafting Grid Inventory Player (Slot 1, 2, 3, 4)
        for (int slot = 1; slot <= 4; slot++) {
            if (handler.getSlot(slot).getStack().getItem() != Items.BONE_MEAL) {
                for (int i = 9; i < 45; i++) {
                    if (handler.getSlot(i).getStack().getItem() == Items.BONE_MEAL) {
                        mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.PICKUP, mc.player);
                        mc.interactionManager.clickSlot(handler.syncId, slot, 1, SlotActionType.PICKUP, mc.player); // Right click 1 item

                        if (!handler.getCursorStack().isEmpty()) {
                            mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.PICKUP, mc.player);
                        }
                        break;
                    }
                }
            }
        }

        // Pastikan keempat slot terisi Bone Meal
        for (int slot = 1; slot <= 4; slot++) {
            if (handler.getSlot(slot).getStack().getItem() != Items.BONE_MEAL) return false;
        }

        return true;
    }

    private void dropOutputToGround(ScreenHandler handler) {
        if (mc.interactionManager == null || mc.player == null) return;
        mc.interactionManager.clickSlot(handler.syncId, 0, 1, SlotActionType.THROW, mc.player);
    }

    private boolean hasItemInGridOrOutput(ScreenHandler handler, int gridSlots) {
        for (int i = 0; i < gridSlots; i++) {
            if (!handler.getSlot(i).getStack().isEmpty()) return true;
        }
        return false;
    }

    private void flushOutputAndGrid(ScreenHandler handler, int gridSlots) {
        if (mc.interactionManager == null || mc.player == null) return;

        if (!handler.getSlot(0).getStack().isEmpty()) {
            mc.interactionManager.clickSlot(handler.syncId, 0, 0, SlotActionType.QUICK_MOVE, mc.player);
        }

        for (int i = 1; i < gridSlots; i++) {
            if (!handler.getSlot(i).getStack().isEmpty()) {
                mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.QUICK_MOVE, mc.player);
            }
        }
    }

    private boolean hasValidRecipeMaterials(PlayerScreenHandler handler) {
        Mode mode = craftMode.get();
        if (mode == Mode.BONE_TO_BONEMEAL) return hasItem(handler, Items.BONE);
        if (mode == Mode.BONEMEAL_TO_BONEBLOCK) return hasItem(handler, Items.BONE_MEAL);
        return hasItem(handler, Items.BONE) || hasItem(handler, Items.BONE_MEAL);
    }

    private boolean hasItem(PlayerScreenHandler handler, Item item) {
        if (mc.player == null) return false;

        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            if (mc.player.getInventory().getStack(i).getItem() == item) return true;
        }

        if (handler != null) {
            for (int i = 1; i <= 4; i++) {
                if (handler.getSlot(i).getStack().getItem() == item) return true;
            }
        }

        return false;
    }
}
