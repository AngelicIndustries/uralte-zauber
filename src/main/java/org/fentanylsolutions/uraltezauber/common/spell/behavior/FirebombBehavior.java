package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFirebomb;
import org.fentanylsolutions.uraltezauber.common.spell.FirebombStats;

/** Official 1.12 Firebomb spell launch behavior. */
public final class FirebombBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.firebomb";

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
        FirebombStats stats = FirebombStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        EntityFirebomb bomb = context.hasCaster()
            ? new EntityFirebomb(context.getWorld(), context.requireCaster(), stats)
            : new EntityFirebomb(
                context.getWorld(),
                context.getOwner(),
                context.getX(),
                context.getY(),
                context.getZ(),
                context.getDirection(),
                stats);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(bomb);
        if (spawned) {
            float pitch = 0.4F / (context.getWorld().rand.nextFloat() * 0.4F + 0.8F);
            SpellBehaviorEffects.playSound(context, CAST_SOUND, 0.5F, pitch);
        }
        return spawned;
    }

}
