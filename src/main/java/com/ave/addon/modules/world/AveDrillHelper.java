package com.ave.addon.modules.world;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Direction;

@SuppressWarnings({"unused"})
public class AveDrillHelper extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> activeWhenUsingPickaxe = sgGeneral.add(new BoolSetting.Builder()
        .name("active-when-using-pickaxe")
        .description("Only trigger drill helper rotation spoofing when holding a pickaxe.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> onlySendPacketRotation = sgGeneral.add(new BoolSetting.Builder()
        .name("only-send-packet-rotation")
        .description("Directly send rotation C2S packets to the server instead of applying Meteor internal client rotation.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> breakThreshold = sgGeneral.add(new DoubleSetting.Builder()
        .name("break-threshold")
        .description("Trigger rotation spoofing only when block break progress exceeds this ratio (e.g. 0.85 = 85% broken).")
        .defaultValue(0.85)
        .min(0.1)
        .max(0.99)
        .sliderMin(0.5)
        .sliderMax(0.95)
        .build()
    );

    private Float lastSpoofedYaw = null;
    private Float lastSpoofedPitch = null;

    public AveDrillHelper(Category category) {
        super(category, "ave-drill-helper", "Keep the drill's 3×3×1 mining shape fixed for all mining directions, including up and down, right before the block is destroyed.");
    }

    @Override
    public void onDeactivate() {
        resetCache();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            resetCache();
            return;
        }

        // 1. Filter Item Pickaxe
        if (activeWhenUsingPickaxe.get()) {
            ItemStack stack = mc.player.getMainHandStack();
            if (stack.isEmpty() || !stack.isIn(ItemTags.PICKAXES)) {
                resetCache();
                return;
            }
        }

        // 2. Cek aksi mining player
        boolean isMining = mc.options.attackKey.isPressed();

        if (isMining && mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.BLOCK) {
            BlockHitResult blockHit = (BlockHitResult) mc.crosshairTarget;
            Direction side = blockHit.getSide();

            // 3. Hanya aktif saat menambang vertikal (UP / DOWN)
            if (side == Direction.UP || side == Direction.DOWN) {
                // Ambil progress kehancuran blok dari ClientPlayerInteractionManager (0.0F - 1.0F)
                float currentProgress = mc.interactionManager.getBlockBreakingProgress();

                // Trigger rotasi HANYA saat blok hampir hancur
                if (currentProgress >= breakThreshold.get().floatValue()) {
                    float targetYaw = mc.player.getYaw();
                    float targetPitch = 0.0F; // Kunci Pitch ke depan ( horizontal plane )

                    if (onlySendPacketRotation.get()) {
                        // MODE PACKET ONLY: Kirim paket rotasi langsung ke server
                        if (lastSpoofedYaw == null || lastSpoofedPitch == null || !lastSpoofedYaw.equals(targetYaw) || !lastSpoofedPitch.equals(targetPitch)) {
                            if (mc.getNetworkHandler() != null) {
                                mc.getNetworkHandler().sendPacket(
                                    new PlayerMoveC2SPacket.LookAndOnGround(
                                        targetYaw,
                                        targetPitch,
                                        mc.player.isOnGround(),
                                        mc.player.horizontalCollision
                                    )
                                );
                            }
                            lastSpoofedYaw = targetYaw;
                            lastSpoofedPitch = targetPitch;
                        }
                    } else {
                        // MODE SILENT ROTATION: Gunakan Meteor internal Rotation system
                        Rotations.rotate(targetYaw, targetPitch);
                    }
                    return;
                }
            }
        }

        // Jika blok tidak lagi dalam progres hampir hancur, bersihkan cache
        resetCache();
    }

    private void resetCache() {
        lastSpoofedYaw = null;
        lastSpoofedPitch = null;
    }
}
