package industries.angelic.uraltezauber.api.scroll;

import net.minecraft.item.ItemStack;

import industries.angelic.uraltezauber.api.spell.SpellContainerItem;
import industries.angelic.uraltezauber.api.workbench.ArcaneWorkbenchItem;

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
