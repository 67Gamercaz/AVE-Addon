package com.ave.addon.modules.camera;

import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveScreenTweaks extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgGui = settings.createGroup("GUI");

    // --- GENERAL SETTINGS ---
    public final Setting<Boolean> customResolution = sgGeneral.add(new BoolSetting.Builder()
        .name("custom-screen-width-and-height")
        .description("Allows you to customize your gameplay camera resolution.")
        .defaultValue(false)
        .build()
    );

    public final Setting<Double> widthSetting = sgGeneral.add(new DoubleSetting.Builder()
        .name("width")
        .description("Custom gameplay screen width.")
        .defaultValue(1920.000)
        .min(1.000)
        .max(Double.MAX_VALUE)
        .sliderMin(100.000)
        .sliderMax(3840.000)
        .visible(customResolution::get)
        .build()
    );

    public final Setting<Double> heightSetting = sgGeneral.add(new DoubleSetting.Builder()
        .name("height")
        .description("Custom gameplay screen height.")
        .defaultValue(1080.000)
        .min(1.000)
        .max(Double.MAX_VALUE)
        .sliderMin(100.000)
        .sliderMax(2160.000)
        .visible(customResolution::get)
        .build()
    );

    public final Setting<Boolean> autoDisableOnLeave = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-disable-on-leave")
        .description("Automatically turns off Screen Tweaks when leaving a server or closing the game.")
        .defaultValue(true)
        .build()
    );

    // --- GUI SETTINGS ---
    public final Setting<Boolean> dropAllContainer = sgGui.add(new BoolSetting.Builder()
        .name("drop-all-items-on-container")
        .description("Adds a button to container GUIs to drop all contained items.")
        .defaultValue(false)
        .build()
    );

    public final Setting<Integer> delayDropAll = sgGui.add(new IntSetting.Builder()
        .name("delay-drop-all-items")
        .description("Delay in ticks between dropping container slots.")
        .defaultValue(10)
        .min(1)
        .sliderMin(1)
        .sliderMax(100)
        .visible(dropAllContainer::get)
        .build()
    );

    private boolean droppingActive = false;
    private int currentSlotIndex = 0;
    private int timer = 0;

    public AveScreenTweaks(Category category) {
        super(category, "ave-screen-tweaks", "Allows you to adjust your screen resolution and container GUI tweaks!");
    }

    @Override
    public void onDeactivate() {
        droppingActive = false;
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent event) {
        if (autoDisableOnLeave.get() && isActive()) {
            toggle();
        }
    }

    public void startDroppingContainerItems() {
        if (mc.currentScreen instanceof HandledScreen<?>) {
            droppingActive = true;
            currentSlotIndex = 0;
            timer = 0;
        }
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (!droppingActive) return;

        if (!(mc.currentScreen instanceof HandledScreen<?> handledScreen) || mc.interactionManager == null) {
            droppingActive = false;
            return;
        }

        timer++;
        if (timer < delayDropAll.get()) return;
        timer = 0;

        var handler = handledScreen.getScreenHandler();
        int containerSlotsCount = handler.slots.size() - 36;

        while (currentSlotIndex < containerSlotsCount) {
            Slot slot = handler.slots.get(currentSlotIndex);
            currentSlotIndex++;

            if (slot.hasStack()) {
                mc.interactionManager.clickSlot(
                    handler.syncId,
                    slot.id,
                    1,
                    SlotActionType.THROW,
                    mc.player
                );
                return;
            }
        }

        droppingActive = false;
    }
}
