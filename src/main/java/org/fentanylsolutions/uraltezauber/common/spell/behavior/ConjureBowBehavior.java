package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.common.item.ItemSpectralBow;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Exact player-only 1.12 Conjure Bow behavior with hardened lifetime data. */
public final class ConjureBowBehavior extends ConjureItemBehavior {

    public ConjureBowBehavior() {
        super(SpellIds.CONJURE_BOW, ModItems.SPECTRAL_BOW, ItemSpectralBow.TRANSITION_TICKS);
    }
}
