package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicMissile;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class MagicMissileBehavior implements SpellBehavior {

    @Override
    public boolean cast(SpellCastContext context) {
        double resolvedDamage = context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        double resolvedRange = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (resolvedDamage > Float.MAX_VALUE || resolvedRange <= 0) {
            return false;
        }
        return context.getWorld()
            .spawnEntityInWorld(
                new EntityMagicMissile(context.getWorld(), context.getCaster(), (float) resolvedDamage, resolvedRange));
    }
}
