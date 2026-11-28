package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.item.ItemStack;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.item.ItemFlamecatcher;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class FlamecatcherBehavior extends ConjureItemBehavior {

    public FlamecatcherBehavior() {
        super(SpellIds.FLAMECATCHER, ModItems.FLAMECATCHER, ItemFlamecatcher.TRANSITION_TICKS);
    }

    @Override
    protected boolean initializeExtras(SpellCastContext context, ItemStack stack) {
        int shots = context.getProfile()
            .scale(BuiltInSpellProperties.SHOT_COUNT, BuiltInSpellModifiers.POTENCY, SpellRounding.FLOOR);
        if (shots <= 0) return false;
        ItemFlamecatcher.initialize(
            stack,
            shots,
            context.getProfile()
                .base(BuiltInSpellProperties.DAMAGE)
                .floatValue(),
            context.getProfile()
                .base(BuiltInSpellProperties.BURN_DURATION),
            context.getProfile()
                .base(BuiltInSpellProperties.RANGE));
        return true;
    }
}
