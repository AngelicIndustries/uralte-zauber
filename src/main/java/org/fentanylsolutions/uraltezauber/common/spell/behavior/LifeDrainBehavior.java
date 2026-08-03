package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class LifeDrainBehavior extends ContinuousRaySpellBehavior {

    private static final int DAMAGE_INTERVAL = 10;

    @Override
    protected boolean onEntityHit(ContinuousSpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living) || !SpellDamage.canAffect(context.getOwner(), living)) {
            return true;
        }
        if (isDamageTick(context.getCastingTick())) {
            float damage = (float) context.getProfile()
                .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
            boolean damaged = SpellDamage.attackDirectWithoutKnockback(
                SpellIds.LIFE_DRAIN,
                context.getOwner(),
                living,
                damage,
                SpellDamageType.MAGIC);
            if (damaged && context.hasCaster()) {
                float healFactor = context.getProfile()
                    .getDefinition()
                    .getBaseProperties()
                    .require(BuiltInSpellProperties.HEAL_FACTOR)
                    .floatValue();
                context.requireCaster()
                    .heal(healingAmount(damage, healFactor));
            }
        }
        return true;
    }

    @Override
    protected boolean onBlockHit(ContinuousSpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected boolean onMiss(ContinuousSpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected void afterSuccessfulTick(ContinuousSpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.LIFE_DRAIN,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
    }

    static boolean isDamageTick(int castingTick) {
        return castingTick % DAMAGE_INTERVAL == 0;
    }

    static float healingAmount(float damage, float healFactor) {
        return damage * healFactor;
    }
}
