package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellMovement;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.transportation.RandomTeleportation;

/** Official Banish ray, with the upstream radius precedence bug corrected. */
public final class BanishBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.banish";

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living) || !SpellDamage.canAffect(context.getOwner(), living))
            return true;
        if (!SpellMovement.canMove(context, living)) {
            SpellBehaviorEffects.resisted(context.getCaster());
            return true;
        }

        double minimumDistance = context.getProfile()
            .base(BuiltInSpellProperties.MINIMUM_TELEPORT_DISTANCE);
        double maximumDistance = context.getProfile()
            .base(BuiltInSpellProperties.MAXIMUM_TELEPORT_DISTANCE);
        double multiplier = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.BLAST_RADIUS);
        double departureX = living.posX;
        double departureY = living.posY;
        double departureZ = living.posZ;
        boolean teleported = RandomTeleportation.teleport(living, minimumDistance, maximumDistance, multiplier);
        if (teleported) {
            UralteZauberNetwork.sendSpellEntityEffect(SpellIds.BANISH, living, departureX, departureY, departureZ);
            living.worldObj.playSoundAtEntity(living, CAST_SOUND, 1, 1);
        } else SpellBehaviorEffects.resisted(context.getCaster());
        return true;
    }

    /** Allies and protected creatures are invalid targets. An anchor resists a valid cast. */
    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        String refusal = super.refuseEntity(context, trace, target);
        if (refusal != null || context.getWorld().isRemote) return refusal;
        return target instanceof EntityLivingBase living && !SpellMovement.allowsMovement(context.getOwner(), living)
            ? NOT_A_TARGET
            : null;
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
            SpellIds.BANISH,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
    }
}
