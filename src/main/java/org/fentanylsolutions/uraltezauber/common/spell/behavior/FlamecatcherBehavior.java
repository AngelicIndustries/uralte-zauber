package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.item.ItemFlamecatcher;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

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
                .getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE)
                .floatValue(),
            context.getProfile()
                .getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.BURN_DURATION),
            context.getProfile()
                .getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        return true;
    }
}
