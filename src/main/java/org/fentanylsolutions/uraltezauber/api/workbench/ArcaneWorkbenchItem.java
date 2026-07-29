package org.fentanylsolutions.uraltezauber.api.workbench;

import net.minecraft.item.ItemStack;

/**
 * Item which can define the spell-socket layout of an Arcane Workbench.
 *
 * <p>
 * Apply semantics remain server-owned by the workbench. This deliberately
 * narrow interface is safe for add-ons and does not expose mutable tile
 * internals.
 * </p>
 */
public interface ArcaneWorkbenchItem {

    default boolean canPlaceInArcaneWorkbench(ItemStack stack) {
        return true;
    }

    int getWorkbenchSpellSlotCount(ItemStack stack);
}
