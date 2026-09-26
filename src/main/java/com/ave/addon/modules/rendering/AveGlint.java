package com.ave.addon.modules.rendering;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import java.util.List;
@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class AveGlint extends Module {
    public enum Mode {
        All,
        Held,
        Armor,
        Selected
    }
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    public final Setting<Mode> mode = sgGeneral.add(new EnumSetting.Builder<Mode>()
        .name("mode")
        .description("Determines which items receive the glint effect.")
        .defaultValue(Mode.All)
        .build()
    );
    public final Setting<Boolean> onlyNonEnchanted = sgGeneral.add(new BoolSetting.Builder()
        .name("only-non-enchanted")
        .description("Only applies the custom glint to items that don't already have a vanilla enchantment glint.")
        .defaultValue(false)
        .build()
    );
    public final Setting<List<Item>> items = sgGeneral.add(new ItemListSetting.Builder()
        .name("items")
        .description("Items that will receive the glint when Mode is set to Selected.")
        .visible(() -> mode.get() == Mode.Selected)
        .build()
    );
    public AveGlint(Category category) {
        super(category, "ave-glint", "Applies a visual enchantment glint effect to items.");
    }
    public boolean shouldApply(ItemStack stack, boolean isHeld, boolean isArmor, boolean originalGlint) {
        if (!isActive()) return false;
        if (onlyNonEnchanted.get() && originalGlint) return false;
        return switch (mode.get()) {
            case All -> true;
            case Held -> isHeld;
            case Armor -> isArmor;
            case Selected -> items.get().contains(stack.getItem());
        };
    }
}
