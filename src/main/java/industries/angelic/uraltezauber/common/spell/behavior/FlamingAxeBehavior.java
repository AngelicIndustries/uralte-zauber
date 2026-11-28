package industries.angelic.uraltezauber.common.spell.behavior;

import industries.angelic.uraltezauber.common.item.ItemFlamingAxe;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Player-only Flaming Axe conjuration using the shared temporary-item flow. */
public final class FlamingAxeBehavior extends ConjureItemBehavior {

    public FlamingAxeBehavior() {
        super(SpellIds.FLAMING_AXE, ModItems.FLAMING_AXE, ItemFlamingAxe.TRANSITION_TICKS);
    }
}
