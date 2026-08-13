package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.common.item.ItemFlamingAxe;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Player-only Flaming Axe conjuration using the shared temporary-item flow. */
public final class FlamingAxeBehavior extends ConjureItemBehavior {

    public FlamingAxeBehavior() {
        super(SpellIds.FLAMING_AXE, ModItems.FLAMING_AXE, ItemFlamingAxe.TRANSITION_TICKS);
    }
}
