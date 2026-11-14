package com.ave.addon.modules.misc;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import com.google.gson.JsonObject;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.TypedEntityData;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.network.packet.c2s.play.CreativeInventoryActionC2SPacket;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveGetCommandBlock extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<String> commandSetting = sgGeneral.add(new StringSetting.Builder()
        .name("command")
        .description("The command to embed inside the command block.")
        .defaultValue("say AVE command block")
        .build()
    );

    private final Setting<Boolean> autoRun = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-run")
        .description("Command block automatically activates without needing redstone (Always Active).")
        .defaultValue(true)
        .build()
    );

    public AveGetCommandBlock(Category category) {
        super(category, "ave-get-command-block", "Gives a custom Armor Stand that spawns a real Command Block when placed.");
    }

    @Override
    public void onActivate() {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            toggle();
            return;
        }

        if (!mc.player.getAbilities().creativeMode) {
            ChatUtils.error("You must be in real Creative Mode to use this module!");
            toggle();
            return;
        }

        NbtCompound armorStandNbt = new NbtCompound();
        armorStandNbt.putString("id", "minecraft:armor_stand");

        // Menyimpan tag identifikasi menggunakan Command Tags list ("Tags")
        NbtList tagsList = new NbtList();
        tagsList.add(NbtString.of("AveCustomSpawner"));
        if (autoRun.get()) tagsList.add(NbtString.of("AveAutoRun"));
        armorStandNbt.put("Tags", tagsList);

        // JSON-escape command agar tanda kutip dan karakter khusus tidak merusak nama.
        JsonObject customName = new JsonObject();
        customName.addProperty("text", commandSetting.get());
        armorStandNbt.putString("CustomName", customName.toString());

        // Menggunakan TypedEntityData standar 1.21.11
        ItemStack armorStandStack = new ItemStack(Items.ARMOR_STAND);
        armorStandStack.set(
            DataComponentTypes.ENTITY_DATA,
            TypedEntityData.create(EntityType.ARMOR_STAND, armorStandNbt)
        );
        armorStandStack.setCount(1);

        int selectedSlot = 36 + mc.player.getInventory().getSelectedSlot();
        mc.player.networkHandler.sendPacket(new CreativeInventoryActionC2SPacket(selectedSlot, armorStandStack));

        ChatUtils.info("Gave custom Armor Stand. Command payload: %s", commandSetting.get());

        toggle();
    }
}
