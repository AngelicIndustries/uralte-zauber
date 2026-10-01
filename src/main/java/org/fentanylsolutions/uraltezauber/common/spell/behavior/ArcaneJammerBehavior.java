package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectStrength;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class ArcaneJammerBehavior extends RaySpellBehavior {

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (target instanceof EntityLivingBase living && ModPotions.arcaneJammer != null
            && SpellDamage.canAffect(context.getOwner(), living)) {
            int duration = context.getProfile()
                .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
            int amplifier = SpellEffectStrength.applyStandardBonus(
                context.getProfile()
                    .getDefinition()
                    .getBaseProperties()
                    .require(BuiltInSpellProperties.EFFECT_STRENGTH),
                context.getProfile()
                    .getModifiers()
                    .get(BuiltInSpellModifiers.POTENCY));
            living.addPotionEffect(new PotionEffect(ModPotions.arcaneJammer.id, duration, amplifier));
        }
        return true;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.ARCANE_JAMMER,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        SpellBehaviorEffects.playSound(
            context,
            "uraltezauber:spell.arcane_jammer",
            0.7F,
            1 + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F));
    }
}
