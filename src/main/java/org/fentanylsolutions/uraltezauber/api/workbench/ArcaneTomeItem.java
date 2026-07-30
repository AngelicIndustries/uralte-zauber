package org.fentanylsolutions.uraltezauber.api.workbench;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;

/**
 * Tier-bearing workbench upgrade accepted by the standard wand upgrader.
 */
public interface ArcaneTomeItem {

    /**
     * Returns the tier this stack upgrades a wand to, or {@code null} when the
     * stack is malformed.
     */
    SpellTier getTargetTier(ItemStack stack);
}
