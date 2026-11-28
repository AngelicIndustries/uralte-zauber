package industries.angelic.uraltezauber.common.spell.behavior;

import industries.angelic.uraltezauber.common.item.ItemFrostAxe;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Player-only Frost Axe conjuration using the shared temporary-item flow. */
public final class FrostAxeBehavior extends ConjureItemBehavior {

    public FrostAxeBehavior() {
        super(SpellIds.FROST_AXE, ModItems.FROST_AXE, ItemFrostAxe.TRANSITION_TICKS);
    }
}
