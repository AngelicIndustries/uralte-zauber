package industries.angelic.uraltezauber.common.spell.behavior;

import industries.angelic.uraltezauber.common.item.ItemSpectralPickaxe;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Exact player-only 1.12 Conjure Pickaxe behavior with hardened lifetime data. */
public final class ConjurePickaxeBehavior extends ConjureItemBehavior {

    public ConjurePickaxeBehavior() {
        super(SpellIds.CONJURE_PICKAXE, ModItems.SPECTRAL_PICKAXE, ItemSpectralPickaxe.TRANSITION_TICKS);
    }
}
