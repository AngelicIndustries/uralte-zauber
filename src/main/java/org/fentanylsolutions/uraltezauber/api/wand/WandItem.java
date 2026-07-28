package org.fentanylsolutions.uraltezauber.api.wand;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;

/**
 * Casting contract for wand items supplied by Uralte Zauber or an add-on.
 */
public interface WandItem {

    int getManaCapacity(ItemStack stack);

    int getSpellSlotCount(ItemStack stack);

    SpellTier getTier(ItemStack stack);

    default SpellModifiers getSpellModifiers(ItemStack stack) {
        return SpellModifiers.empty();
    }
}
