package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.common.item.ItemSpectralSword;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Exact player-only 1.12 Conjure Sword behavior with hardened lifetime data. */
public final class ConjureSwordBehavior extends ConjureItemBehavior {

    public ConjureSwordBehavior() {
        super(SpellIds.CONJURE_SWORD, ModItems.SPECTRAL_SWORD, ItemSpectralSword.TRANSITION_TICKS);
    }
}
