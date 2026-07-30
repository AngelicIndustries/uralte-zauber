package org.fentanylsolutions.uraltezauber.api.wand;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.workbench.ArcaneWorkbenchItem;

/**
 * Casting contract for wand items supplied by Uralte Zauber or an add-on.
 */
public interface WandItem extends ArcaneWorkbenchItem {

    int FULL_MANA_BAR_COLOR = 0xff8bfe;
    int EMPTY_MANA_BAR_COLOR = 0x8e2ee4;

    int getManaCapacity(ItemStack stack);

    int getSpellSlotCount(ItemStack stack);

    @Override
    default int getWorkbenchSpellSlotCount(ItemStack stack) {
        return getSpellSlotCount(stack);
    }

    SpellTier getTier(ItemStack stack);

    /**
     * Returns this wand's elemental affinity, or {@code null} for a neutral
     * wand.
     */
    default SpellElement getElement(ItemStack stack) {
        return null;
    }

    /**
     * Creates the empty item stack which should replace this wand when it is
     * upgraded to the supplied tier. Uralte Zauber copies the original NBT and
     * restores its exact mana value after this hook returns.
     *
     * @return a compatible wand of {@code targetTier}, or {@code null} when
     *         this wand has no tier-upgrade path
     */
    default ItemStack createTierUpgradeStack(ItemStack stack, SpellTier targetTier) {
        return null;
    }

    default SpellModifiers getSpellModifiers(ItemStack stack) {
        return SpellModifiers.empty();
    }

    default int getManaBarColor(ItemStack stack) {
        int capacity = Math.max(1, getManaCapacity(stack));
        float depleted = 1 - (float) WandData.getMana(stack, capacity) / capacity;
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
