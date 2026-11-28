package industries.angelic.uraltezauber.common.spell.behavior;

import industries.angelic.uraltezauber.common.item.ItemSpectralSword;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Exact player-only 1.12 Conjure Sword behavior with hardened lifetime data. */
public final class ConjureSwordBehavior extends ConjureItemBehavior {

    public ConjureSwordBehavior() {
        super(SpellIds.CONJURE_SWORD, ModItems.SPECTRAL_SWORD, ItemSpectralSword.TRANSITION_TICKS);
    }
}
