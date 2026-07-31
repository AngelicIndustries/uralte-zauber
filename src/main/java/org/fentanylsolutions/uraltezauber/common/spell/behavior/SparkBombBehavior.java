package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySparkBomb;
import org.fentanylsolutions.uraltezauber.common.spell.SparkBombStats;

/** Official 1.12 Spark Bomb spell launch behavior. */
public final class SparkBombBehavior implements SpellBehavior {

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
        SparkBombStats stats = SparkBombStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        EntitySparkBomb bomb = context.hasCaster()
            ? new EntitySparkBomb(context.getWorld(), context.requireCaster(), stats)
            : new EntitySparkBomb(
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
            SpellBehaviorEffects.playSound(context, "random.bow", 0.5F, pitch);
        }
        return spawned;
    }
}
