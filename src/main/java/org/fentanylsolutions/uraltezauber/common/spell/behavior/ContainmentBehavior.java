package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectStrength;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class ContainmentBehavior extends RaySpellBehavior {

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity entity) {
        if (entity instanceof EntityLivingBase target && ModPotions.containment != null
            && canContain(context, target)) {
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
            if (duration > 0) target.addPotionEffect(new PotionEffect(ModPotions.containment.id, duration, amplifier));
        }
        return true;
    }

    private static boolean canContain(SpellCastContext context, EntityLivingBase target) {
        if (target.worldObj != context.getWorld() || target.worldObj.isRemote) return false;
        // A dispenser retains its placer's identity. Deliberately standing in one's own
        // Containment ray is self-application, not hostile movement against an ally.
        if (context.getSource() == SpellCastSource.DISPENSER && !context.hasCaster()
            && context.getOwner()
                .getId()
                .equals(target.getUniqueID())) {
            return SpellProtections.canMove(context.getOwner(), target);
        }
        return SpellMovement.canMove(context, target);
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
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.CONTAINMENT,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.containment", 1, 1);
    }
}
