package industries.angelic.uraltezauber.common.spell.behavior;

import industries.angelic.uraltezauber.common.item.ItemSpectralBow;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Exact player-only 1.12 Conjure Bow behavior with hardened lifetime data. */
public final class ConjureBowBehavior extends ConjureItemBehavior {

    public ConjureBowBehavior() {
        super(SpellIds.CONJURE_BOW, ModItems.SPECTRAL_BOW, ItemSpectralBow.TRANSITION_TICKS);
    }
}
