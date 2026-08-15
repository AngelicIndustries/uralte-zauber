package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceCharge;
import org.fentanylsolutions.uraltezauber.common.spell.IceChargeStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Official player, NPC, dispenser, and command launch behavior for Ice Charge. */
public final class IceChargeBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.ice_charge";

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
        IceChargeStats stats = IceChargeStats.resolve(
            context.getProfile(),
            SpellDataManager.current()
                .require(SpellIds.ICE_SHARD));
        if (!stats.isSupported()) {
            return false;
        }
        EntityIceCharge charge = context.hasCaster()
            ? new EntityIceCharge(context.getWorld(), context.requireCaster(), stats)
            : new EntityIceCharge(
                context.getWorld(),
                context.getOwner(),
                context.getX(),
                context.getY(),
                context.getZ(),
                context.getDirection(),
                stats);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(charge);
        if (spawned) {
            float pitch = 1.6F + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F);
            SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, pitch);
        }
        return spawned;
    }
}
