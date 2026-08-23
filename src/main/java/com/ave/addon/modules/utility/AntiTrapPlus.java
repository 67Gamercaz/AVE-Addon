package com.ave.addon.modules.utility;

import com.google.common.collect.Sets;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AntiTrapPlus extends Module {

    public enum Mode {
        HideAndShow("Hide and Show"),
        DestroyEntities("Destroy Entities");

        private final String title;
        Mode(String title) { this.title = title; }
        @Override public String toString() { return title; }
    }

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    // 1. Mode Selector (Hanya HideAndShow & DestroyEntities)
    private final Setting<Mode> mode = sgGeneral.add(new EnumSetting.Builder<Mode>()
        .name("mode")
        .description("Choose how to handle target entities.")
        .defaultValue(Mode.HideAndShow)
        .onChanged(v -> reloadRenderer())
        .build()
    );

    private final Setting<Boolean> allEntitiesExceptPlayer = sgGeneral.add(new BoolSetting.Builder()
        .name("all-entities-except-player")
        .description("Target all entities except players.")
        .defaultValue(false)
        .onChanged(v -> reloadRenderer())
        .build()
    );

    private final Setting<Set<EntityType<?>>> specificEntities = sgGeneral.add(new EntityTypeListSetting.Builder()
        .name("specific-entities")
        .description("Select specific entity types to target.")
        .defaultValue(Sets.newHashSet(EntityType.ARMOR_STAND, EntityType.CHEST_MINECART))
        .visible(() -> !allEntitiesExceptPlayer.get())
        .onChanged(v -> reloadRenderer())
        .build()
    );

    private static AntiTrapPlus INSTANCE = null;

    public AntiTrapPlus(Category category) {
        super(category, "anti-trap-+", "Locally hides or destroys trap entities to clear your view.");
    }

    @Override
    public void onActivate() {
        INSTANCE = this;
        reloadRenderer();
    }

    @Override
    public void onDeactivate() {
        INSTANCE = null;
        reloadRenderer();
    }

    // Refresh renderer visual game saat settingan/mode berubah
    private void reloadRenderer() {
        if (mc.worldRenderer != null) {
            mc.worldRenderer.reload();
        }
    }

    // Panggilan statis khusus untuk EntityMixin (Mode HideAndShow)
    public static boolean shouldHideEntity(Entity entity) {
        if (INSTANCE == null || !INSTANCE.isActive()) return false;
        if (INSTANCE.mode.get() != Mode.HideAndShow) return false;

        return INSTANCE.shouldTarget(entity);
    }

    // Panggilan statis khusus untuk Tick (Mode Destroy)
    public static boolean shouldDestroyEntity(Entity entity) {
        if (INSTANCE == null || !INSTANCE.isActive()) return false;
        if (INSTANCE.mode.get() != Mode.DestroyEntities) return false;

        return INSTANCE.shouldTarget(entity);
    }

    // Tick Listener HANYA aktif saat mode DestroyEntities
    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.world == null || mode.get() != Mode.DestroyEntities) return;

        List<Entity> entitiesToProcess = new ArrayList<>();
        for (Entity e : mc.world.getEntities()) {
            entitiesToProcess.add(e);
        }

        for (Entity entity : entitiesToProcess) {
            if (shouldDestroyEntity(entity)) {
                entity.discard(); // Client-side discard
            }
        }
    }

    private boolean shouldTarget(Entity entity) {
        if (entity == null || entity == mc.player) return false;

        if (allEntitiesExceptPlayer.get()) {
            return entity.getType() != EntityType.PLAYER;
        }

        return specificEntities.get().contains(entity.getType());
    }
}
