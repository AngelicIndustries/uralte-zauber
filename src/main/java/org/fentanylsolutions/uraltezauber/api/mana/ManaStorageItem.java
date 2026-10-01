package org.fentanylsolutions.uraltezauber.api.mana;

import net.minecraft.item.ItemStack;

/** Rechargeable equipment; reads must not mutate the stack, writes must clamp to its capacity. */
public interface ManaStorageItem {

    int FULL_MANA_BAR_COLOR = 0xff8bfe;
    int EMPTY_MANA_BAR_COLOR = 0x8e2ee4;

    int getManaCapacity(ItemStack stack);

    int getMana(ItemStack stack);

    void setMana(ItemStack stack, int mana);

    default int getManaBarColor(ItemStack stack) {
        float depleted = 1 - (float) getMana(stack) / Math.max(1, getManaCapacity(stack));
        return mixManaBarColor(FULL_MANA_BAR_COLOR, EMPTY_MANA_BAR_COLOR, depleted);
    }

    static int mixManaBarColor(int first, int second, float proportion) {
        proportion = Math.max(0, Math.min(1, proportion));
        int red = (int) ((first >> 16 & 255) + ((second >> 16 & 255) - (first >> 16 & 255)) * proportion);
        int green = (int) ((first >> 8 & 255) + ((second >> 8 & 255) - (first >> 8 & 255)) * proportion);
        int blue = (int) ((first & 255) + ((second & 255) - (first & 255)) * proportion);
        return red << 16 | green << 8 | blue;
    }
}
