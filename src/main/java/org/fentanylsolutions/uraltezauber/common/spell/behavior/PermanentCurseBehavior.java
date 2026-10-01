package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.effect.PotionPermanentCurse;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectStrength;

public final class PermanentCurseBehavior extends RaySpellBehavior {

    private final boolean undeath;

    public PermanentCurseBehavior(boolean undeath) {
        this.undeath = undeath;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        var potion = undeath ? ModPotions.curseOfUndeath : ModPotions.curseOfEnfeeblement;
        if (potion != null && target instanceof EntityLivingBase living
            && living.isEntityAlive()
            && SpellDamage.canAffect(context.getOwner(), target))
            living.addPotionEffect(
                PotionPermanentCurse.effect(
                    potion,
                    SpellEffectStrength.applyStandardBonus(
                        context.getProfile()
                            .getDefinition()
                            .getBaseProperties()
                            .require(BuiltInSpellProperties.EFFECT_STRENGTH),
                        context.getProfile()
                            .getModifiers()
                            .get(BuiltInSpellModifiers.POTENCY))));
        return true;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected boolean shouldTreatFailedHitAsMiss(SpellCastContext context, SpellRayTrace trace) {
        return false;
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        var id = context.getProfile()
            .getDefinition()
            .getId();
        UralteZauberNetwork.sendSpellRayEffect(
            id,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell." + id.getResourcePath(), 1, 1.1F);
    }
}
