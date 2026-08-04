package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.common.item.ItemSpectralPickaxe;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Exact player-only 1.12 Conjure Pickaxe behavior with hardened lifetime data. */
public final class ConjurePickaxeBehavior extends ConjureItemBehavior {

    public ConjurePickaxeBehavior() {
        super(SpellIds.CONJURE_PICKAXE, ModItems.SPECTRAL_PICKAXE, ItemSpectralPickaxe.TRANSITION_TICKS);
    }
}
