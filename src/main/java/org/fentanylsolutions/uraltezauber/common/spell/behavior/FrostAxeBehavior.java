package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.common.item.ItemFrostAxe;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Player-only Frost Axe conjuration using the shared temporary-item flow. */
public final class FrostAxeBehavior extends ConjureItemBehavior {

    public FrostAxeBehavior() {
        super(SpellIds.FROST_AXE, ModItems.FROST_AXE, ItemFrostAxe.TRANSITION_TICKS);
    }
}
