package org.fentanylsolutions.uraltezauber.api.scroll;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellContainerItem;
import org.fentanylsolutions.uraltezauber.api.workbench.ArcaneWorkbenchItem;

/**
 * Contract for castable spell scrolls supplied by Uralte Zauber or add-ons.
 */
public interface SpellScrollItem extends SpellContainerItem, ArcaneWorkbenchItem {

    @Override
    default boolean canPlaceInArcaneWorkbench(ItemStack stack) {
        return false;
    }

    @Override
    default int getWorkbenchSpellSlotCount(ItemStack stack) {
        // Keeps the source book visible after a blank scroll becomes bound.
        return 1;
    }
}
