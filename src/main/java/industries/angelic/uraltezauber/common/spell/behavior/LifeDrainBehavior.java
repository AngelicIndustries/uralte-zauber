package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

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
                    .base(BuiltInSpellProperties.HEAL_FACTOR)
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
