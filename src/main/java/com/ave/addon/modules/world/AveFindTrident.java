package com.ave.addon.modules.world;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.Renderer2D;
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
import net.minecraft.client.toast.SystemToast;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3d;

import java.util.*;

@SuppressWarnings({"unused"})
public class AveFindTrident extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.createGroup("Render Settings");
    private final SettingGroup sgNotifications = settings.createGroup("Notifications");

    public enum NotificationMode {
        Off,
        Toast,
        Chat,
        Both
    }

    // --- GENERAL CONFIGURATIONS ---
    private final Setting<Boolean> checkInHand = sgGeneral.add(new BoolSetting.Builder()
        .name("check-in-hand")
        .description("Detect Trident held by players or entities.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> checkMainHand = sgGeneral.add(new BoolSetting.Builder()
        .name("main-hand")
        .description("Detect Trident held in the main hand.")
        .defaultValue(true)
        .visible(checkInHand::get)
        .build()
    );

    private final Setting<Boolean> checkOffhand = sgGeneral.add(new BoolSetting.Builder()
        .name("offhand")
        .description("Detect Trident held in the offhand.")
        .defaultValue(true)
        .visible(checkInHand::get)
        .build()
    );

    private final Setting<Boolean> checkOnGround = sgGeneral.add(new BoolSetting.Builder()
        .name("check-on-ground")
        .description("Detect thrown or dropped Tridents on the ground.")
        .defaultValue(true)
        .build()
    );

    // --- RENDER SETTINGS ---
    private final Setting<Boolean> tracers = sgRender.add(new BoolSetting.Builder()
        .name("tracers")
        .description("Draw tracer lines pointing towards detected Tridents.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> tracersColor = sgRender.add(new ColorSetting.Builder()
        .name("tracers-color")
        .description("Color used for tracer lines.")
        .defaultValue(new SettingColor(0, 80, 255, 255))
        .visible(tracers::get)
        .build()
    );

    private final Setting<Boolean> esp = sgRender.add(new BoolSetting.Builder()
        .name("esp")
        .description("Draw bounding box ESP around detected Tridents.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> espColor = sgRender.add(new ColorSetting.Builder()
        .name("esp-color")
        .description("Color used for ESP box highlights.")
        .defaultValue(new SettingColor(0, 80, 255, 255))
        .visible(esp::get)
        .build()
    );

    private final Setting<Boolean> nametagFloat = sgRender.add(new BoolSetting.Builder()
        .name("nametag-float-for-entity")
        .description("Displays floating nametags above detected Tridents.")
        .defaultValue(false)
        .build()
    );

    private final Setting<String> nametagText = sgRender.add(new StringSetting.Builder()
        .name("nametag-text")
        .description("Format string for nametag. Placeholders: {entity}, {player}, {distance}, {distance-block}.")
        .defaultValue("{entity} {player} - {distance}m")
        .visible(nametagFloat::get)
        .build()
    );

    private final Setting<SettingColor> textColor = sgRender.add(new ColorSetting.Builder()
        .name("text-color")
        .description("Color used for the nametag text.")
        .defaultValue(new SettingColor(255, 255, 255, 255))
        .visible(nametagFloat::get)
        .build()
    );

    private final Setting<Double> nametagScale = sgRender.add(new DoubleSetting.Builder()
        .name("nametag-scale")
        .description("Scale of the floating nametag.")
        .defaultValue(1.5)
        .sliderMin(0.5)
        .sliderMax(5.0)
        .visible(nametagFloat::get)
        .build()
    );

    private final Setting<Boolean> nametagBackground = sgRender.add(new BoolSetting.Builder()
        .name("nametag-background")
        .description("Draw background box behind the nametag text.")
        .defaultValue(true)
        .visible(nametagFloat::get)
        .build()
    );

    private final Setting<SettingColor> backgroundColor = sgRender.add(new ColorSetting.Builder()
        .name("background-color")
        .description("Color used for nametag background.")
        .defaultValue(new SettingColor(0, 0, 0, 150))
        .visible(() -> nametagFloat.get() && nametagBackground.get())
        .build()
    );

    // --- NOTIFICATION SETTINGS ---
    private final Setting<NotificationMode> notificationMode = sgNotifications.add(new EnumSetting.Builder<NotificationMode>()
        .name("notification-mode")
        .description("Display alerts when a Trident is detected.")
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

    private final Set<UUID> notifiedEntities = new HashSet<>();

    public AveFindTrident(Category category) {
        super(category, "ave-find-trident", "ESP, Tracers & Notifications for Tridents held by entities or dropped on ground!");
    }

    @Override
    public void onDeactivate() {
        notifiedEntities.clear();
    }

    private List<Entity> getTridents() {
        List<Entity> list = new ArrayList<>();
        if (mc.world == null || mc.player == null) return list;

        for (Entity entity : mc.world.getEntities()) {
            // 1. Cek Trident yang dipegang entity (Player/Mob)
            if (checkInHand.get() && entity instanceof LivingEntity living && living != mc.player) {
                boolean hasMain = checkMainHand.get() && living.getMainHandStack().isOf(Items.TRIDENT);
                boolean hasOff = checkOffhand.get() && living.getOffHandStack().isOf(Items.TRIDENT);

                if (hasMain || hasOff) {
                    list.add(living);
                    continue;
                }
            }

            // 2. Cek Trident yang dilempar / tertancap di tanah / dropped item
            if (checkOnGround.get()) {
                if (entity instanceof TridentEntity) {
                    list.add(entity);
                } else if (entity instanceof ItemEntity item && item.getStack().isOf(Items.TRIDENT)) {
                    list.add(entity);
                }
            }
        }
        return list;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null || notificationMode.get() == NotificationMode.Off) return;

        List<Entity> targets = getTridents();
        if (targets.isEmpty()) {
            notifiedEntities.clear();
            return;
        }

        List<Entity> newlyFound = new ArrayList<>();

        for (Entity entity : targets) {
            if (!notifiedEntities.contains(entity.getUuid())) {
                newlyFound.add(entity);
                notifiedEntities.add(entity.getUuid());
            }
        }

        if (!newlyFound.isEmpty()) {
            sendNotifications(newlyFound);
        }
    }

    private void sendNotifications(List<Entity> entities) {
        NotificationMode mode = notificationMode.get();
        if (mode == NotificationMode.Off) return;

        boolean allowToast = mode == NotificationMode.Toast || mode == NotificationMode.Both;
        boolean allowChat = mode == NotificationMode.Chat || mode == NotificationMode.Both;

        int toastSent = 0;
        int chatSent = 0;

        for (Entity entity : entities) {
            String name;
            if (entity instanceof PlayerEntity player) {
                name = player.getName().getString();
            } else if (entity instanceof TridentEntity || entity instanceof ItemEntity) {
                name = "Ground Trident";
            } else {
                name = entity.getType().getName().getString();
            }

            int x = (int) entity.getX();
            int y = (int) entity.getY();
            int z = (int) entity.getZ();

            String alertTitle = "Trident Detected!";
            String alertBody = String.format("%s at [%d, %d, %d]", name, x, y, z);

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
                Text msg = Text.literal(" ")
                    .append(Text.literal("[").formatted(Formatting.DARK_GRAY))
                    .append(Text.literal("AVE").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD))
                    .append(Text.literal("] ").formatted(Formatting.DARK_GRAY))
                    .append(Text.literal(name).formatted(Formatting.AQUA, Formatting.BOLD))
                    .append(Text.literal(" detected at ").formatted(Formatting.GRAY))
                    .append(Text.literal(String.format("[%d, %d, %d]", x, y, z)).formatted(Formatting.YELLOW, Formatting.BOLD));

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
        if (mc.world == null || mc.player == null) return;

        List<Entity> targets = getTridents();
        if (targets.isEmpty()) return;

        SettingColor colorEsp = espColor.get();
        Color fillColor = new Color(colorEsp.r, colorEsp.g, colorEsp.b, 35);
        Color outlineColor = new Color(colorEsp.r, colorEsp.g, colorEsp.b, colorEsp.a);

        SettingColor colorTracer = tracersColor.get();
        Color tracerLineColor = new Color(colorTracer.r, colorTracer.g, colorTracer.b, colorTracer.a);

        for (Entity entity : targets) {
            Box box = entity.getBoundingBox();

            // 1. ESP Box
            if (esp.get()) {
                event.renderer.box(
                    box.minX, box.minY, box.minZ,
                    box.maxX, box.maxY, box.maxZ,
                    fillColor,
                    outlineColor,
                    ShapeMode.Both,
                    0
                );
            }

            // 2. Tracers
            if (tracers.get()) {
                Vec3d start = RenderUtils.center;
                Vec3d end = entity.getBoundingBox().getCenter();

                event.renderer.line(
                    start.x, start.y, start.z,
                    end.x, end.y, end.z,
                    tracerLineColor
                );
            }
        }
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.world == null || mc.player == null || !nametagFloat.get()) return;

        List<Entity> targets = getTridents();
        if (targets.isEmpty()) return;

        for (Entity entity : targets) {
            double dist = mc.player.distanceTo(entity);
            String formattedString = parsePlaceholders(nametagText.get(), entity, dist);

            Vector3d pos = new Vector3d(
                entity.getX(),
                entity.getBoundingBox().maxY + 0.3,
                entity.getZ()
            );

            double scale = nametagScale.get();

            if (NametagUtils.to2D(pos, scale)) {
                NametagUtils.begin(pos);

                double width = TextRenderer.get().getWidth(formattedString);
                double height = TextRenderer.get().getHeight();

                double x = -width / 2.0;
                double y = 0;

                // 1. Render Background Quad
                if (nametagBackground.get()) {
                    double padX = 2.0;
                    double padY = 1.0;

                    Renderer2D.COLOR.begin();
                    Renderer2D.COLOR.quad(
                        x - padX, y - padY,
                        width + (padX * 2), height + (padY * 2),
                        backgroundColor.get()
                    );
                    Renderer2D.COLOR.render();
                }

                // 2. Render Text
                TextRenderer.get().render(formattedString, x, y, textColor.get(), true);

                NametagUtils.end();
            }
        }
    }

    private String parsePlaceholders(String template, Entity entity, double distance) {
        String entityTypeName;
        String playerName = "";

        if (entity instanceof PlayerEntity player) {
            entityTypeName = "Player";
            playerName = player.getName().getString();
        } else if (entity instanceof TridentEntity || entity instanceof ItemEntity) {
            entityTypeName = "Trident";
        } else {
            entityTypeName = entity.getType().getName().getString();
        }

        return template
            .replace("{entity}", entityTypeName)
            .replace("{player}", playerName)
            .replace("{name player}", playerName)
            .replace("{distance}", String.format("%.1f", distance))
            .replace("{distance-block}", String.format("%.0f", distance));
    }
}
