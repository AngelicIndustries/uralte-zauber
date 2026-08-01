package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.common.entity.EntityHomingSpark;
import org.fentanylsolutions.uraltezauber.common.spell.HomingSparkStats;

/** Official 1.12 no-gravity guided lightning projectile. */
public final class HomingSparkBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.homing_spark";
    private static final float INACCURACY = 1;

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
        HomingSparkStats stats = HomingSparkStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        EntityHomingSpark spark = context.hasCaster()
            ? new EntityHomingSpark(context.getWorld(), context.requireCaster(), stats)
            : new EntityHomingSpark(
                context.getWorld(),
                context.getOwner(),
                context.getX(),
                context.getY(),
                context.getZ(),
                stats);
        spark.setThrowableHeading(
            context.getDirection().xCoord,
            context.getDirection().yCoord,
            context.getDirection().zCoord,
            calculateLaunchVelocity(stats.getRange()),
            INACCURACY);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(spark);
        if (spawned) {
            float pitch = 0.4F + 0.2F * (context.getWorld().rand.nextFloat() - 0.5F);
            SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, pitch);
        }
        return spawned;
    }

    static float calculateLaunchVelocity(double range) {
        if (range <= 0 || !Double.isFinite(range)) {
            throw new IllegalArgumentException("range must be a positive finite number");
        }
        return (float) (range / EntityHomingSpark.LIFETIME);
    }
}
