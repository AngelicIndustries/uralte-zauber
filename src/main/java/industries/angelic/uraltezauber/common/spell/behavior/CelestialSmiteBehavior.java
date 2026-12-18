package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellEffectIds;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Sky-to-ground radiant strike. Living bodies do not block selection of the impact surface. */
public final class CelestialSmiteBehavior extends RaySpellBehavior {

    @Override
    protected boolean ignoreLivingEntities() {
        return true;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    protected boolean shouldTreatFailedHitAsMiss(SpellCastContext context, SpellRayTrace trace) {
        return false;
    }

    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return null;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 32) return false;
        double x = hit.hitVec.xCoord, y = hit.hitVec.yCoord, z = hit.hitVec.zCoord;
        for (Object candidate : context.getWorld()
            .getEntitiesWithinAABB(
                EntityLivingBase.class,
                AxisAlignedBB.getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius))) {
            EntityLivingBase target = (EntityLivingBase) candidate;
            if (target.getDistanceSq(x, y, z) <= radius * radius) strike(context, target);
        }
        UralteZauberNetwork.sendSpellAreaEffect(SpellIds.CELESTIAL_SMITE, context.getWorld(), x, y, z, radius);
        if (hit.sideHit == 1) UralteZauberNetwork
            .sendSpellAreaEffect(SpellEffectIds.CELESTIAL_SCORCH, context.getWorld(), x, y + .015, z, radius / 2);
        return true;
    }

    static boolean strike(SpellCastContext context, EntityLivingBase target) {
        if (!target.isEntityAlive() || !SpellDamage.canAffect(context.getOwner(), target)) return false;
        float damage = (float) context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        boolean hit = SpellDamage.attackDirectWithoutKnockback(
            SpellIds.CELESTIAL_SMITE,
            context.getOwner(),
            target,
            damage,
            SpellDamageType.RADIANT);
        int seconds = context.getProfile()
            .base(BuiltInSpellProperties.BURN_DURATION);
        if (seconds > 0) target.setFire(seconds);
        return hit;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(
            context,
            EtFuturumAssets
                .soundOrFallback(EtFuturumAssets.ILLUSIONER_PREPARE_BLINDNESS, "uraltezauber:spell.celestial_smite"),
            1,
            1);
    }
}
