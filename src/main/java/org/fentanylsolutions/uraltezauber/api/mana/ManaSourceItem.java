package org.fentanylsolutions.uraltezauber.api.mana;

import net.minecraft.item.ItemStack;

/**
 * An item which can transfer a fixed amount of mana per item through an Arcane
 * Workbench or another compatible recharging implementation.
 */
public interface ManaSourceItem {

    /**
     * Returns the mana supplied by one item in the given stack.
     *
     * @return a positive value when this stack is a valid mana source
     */
    int getManaValue(ItemStack stack);
}
