package com.ave.addon.modules.automation;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.VaultBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.VaultBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveGetTrident extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    // Configuration Settings
    public final Setting<Integer> delayTicks = sgGeneral.add(new IntSetting.Builder()
        .name("delay-(ticks)")
        .description("Delay in ticks before interacting with the Vault.")
        .defaultValue(2)
        .min(0)
        .sliderMin(0)
        .sliderMax(20)
        .build()
    );

    public final Setting<Boolean> statusChat = sgGeneral.add(new BoolSetting.Builder()
        .name("status-(chat)")
        .description("Sends notification messages in chat when Trident is detected and redeemed.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Integer> cooldownTicks = sgGeneral.add(new IntSetting.Builder()
        .name("cooldown-(ticks)")
        .description("Ticks to wait after triggering before checking the same vault again, to avoid spamming.")
        .defaultValue(40)
        .min(0)
        .sliderMin(0)
        .sliderMax(200)
        .build()
    );

    private int timer = 0;
    private int cooldown = 0;

    public AveGetTrident(Category category) {
        super(category, "ave-get-trident", "Allows you to obtain a Trident from Trial Chambers via Vaults.");
    }

    @Override
    public void onActivate() {
        timer = 0;
        cooldown = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;

        // Kalau lagi cooldown, skip dulu (nunggu vault-nya kepakai/consume key)
        if (cooldown > 0) {
            cooldown--;
            return;
        }

        // Pastikan pemain sedang memegang Trial Key atau Ominous Trial Key
        ItemStack mainHand = mc.player.getMainHandStack();
        boolean holdingKey = mainHand.isOf(Items.TRIAL_KEY) || mainHand.isOf(Items.OMINOUS_TRIAL_KEY);

        if (!holdingKey) {
            timer = 0;
            return;
        }

        // Cari Vault BlockEntity terdekat dalam jangkauan (radius 5 blok)
        VaultBlockEntity targetVault = findNearestVault();
        if (targetVault == null) {
            timer = 0;
            return;
        }

        BlockPos vaultPos = targetVault.getPos();
        Vec3d vaultVec = Vec3d.ofCenter(vaultPos);

        // 1. Arahkan Kamera Pemain ke Vault
        Rotations.rotate(Rotations.getYaw(vaultVec), Rotations.getPitch(vaultVec));

        // 2. Baca item yang sedang berputar di dalam vault.
        // Item ditampilkan lewat VaultBlockEntity#getSharedData().getDisplayItem(),
        // BUKAN dari VaultClientData (field itu tidak ada di kelas tsb pada mapping ini),
        // jadi tidak perlu reflection sama sekali.
        ItemStack previewItem = targetVault.getSharedData().getDisplayItem();

        if (previewItem != null && !previewItem.isEmpty() && previewItem.isOf(Items.TRIDENT)) {
            timer++;

            if (timer >= delayTicks.get()) {
                timer = 0;
                cooldown = cooldownTicks.get();

                if (statusChat.get()) {
                    ChatUtils.info("§7[§cAVE§7] §aTrident detected inside Vault! Opening Vault...");
                }

                // 3. Right-click (interact) the vault using the key
                BlockHitResult hitResult = new BlockHitResult(vaultVec, Direction.UP, vaultPos, false);
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hitResult);
                mc.player.swingHand(Hand.MAIN_HAND);
            }
        } else {
            timer = 0;
        }
    }

    /**
     * Mencari Vault BlockEntity terdekat dari posisi player secara aman dalam radius 5 blok
     */
    private VaultBlockEntity findNearestVault() {
        if (mc.player == null || mc.world == null) return null;

        BlockPos playerPos = mc.player.getBlockPos();
        VaultBlockEntity nearestVault = null;
        double nearestDistanceSq = 25.0; // Max reach distance (5 blocks squared)

        int radius = 5;
        BlockPos minPos = playerPos.add(-radius, -radius, -radius);
        BlockPos maxPos = playerPos.add(radius, radius, radius);

        for (BlockPos pos : BlockPos.iterate(minPos, maxPos)) {
            BlockEntity blockEntity = mc.world.getBlockEntity(pos);
            if (blockEntity instanceof VaultBlockEntity vault) {
                if (vault.getCachedState().getBlock() instanceof VaultBlock) {
                    double distSq = playerPos.getSquaredDistance(pos);
                    if (distSq <= nearestDistanceSq) {
                        nearestDistanceSq = distSq;
                        nearestVault = vault;
                    }
                }
            }
        }

        return nearestVault;
    }
}
