package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.ArrayList;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.common.effect.PotionPermanentCurse;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class RemoveCurseBehavior implements SpellBehavior {

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        EntityLivingBase target = SpellBehaviorTargets.casterOrNearestInOriginBlock(context);
        if (target == null || !remove(target)) return false;
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.REMOVE_CURSE, target);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.remove_curse", .7F, 1.2F);
        return true;
    }

    public static boolean remove(EntityLivingBase target) {
        boolean removed = false;
        for (PotionEffect effect : new ArrayList<PotionEffect>(target.getActivePotionEffects()))
            if (PotionPermanentCurse.isCurse(Potion.potionTypes[effect.getPotionID()])) {
                target.removePotionEffect(effect.getPotionID()); // Runs attribute and soulbinding unlink callbacks.
                removed = true;
            }
        return removed;
    }
}
