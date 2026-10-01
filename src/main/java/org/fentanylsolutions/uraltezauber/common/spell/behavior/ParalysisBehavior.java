package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class ParalysisBehavior extends RaySpellBehavior {

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity entity) {
        if (entity instanceof EntityLivingBase living) apply(context, living);
        return true;
    }

    static void apply(SpellCastContext context, EntityLivingBase target) {
        if (ModPotions.paralysis == null || !SpellDamage.canAffect(context.getOwner(), target)) return;
        float damage = (float) context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        SpellDamage.attackDirect(SpellIds.PARALYSIS, context.getOwner(), target, damage, SpellDamageType.SHOCK);
        double duration = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_DURATION)
            * context.getProfile()
                .getModifiers()
                .get(BuiltInSpellModifiers.DURATION);
        double playerFactor = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.PLAYER_EFFECT_DURATION_MULTIPLIER);
        int ticks = duration(duration, playerFactor, target instanceof EntityPlayer);
        if (target.isEntityAlive() && ticks > 0)
            target.addPotionEffect(new PotionEffect(ModPotions.paralysis.id, ticks, 0));
    }

    static int duration(double ticks, double playerMultiplier, boolean player) {
        double result = ticks * (player ? playerMultiplier : 1);
        return !Double.isFinite(result) ? 0 : Math.max(0, (int) Math.min(72000, result));
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return true;
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.PARALYSIS,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.paralysis", 1, 1);
    }
}
