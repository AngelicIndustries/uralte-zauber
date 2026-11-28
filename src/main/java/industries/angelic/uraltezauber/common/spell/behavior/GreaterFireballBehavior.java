package industries.angelic.uraltezauber.common.spell.behavior;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.common.entity.EntityLargeMagicFireball;
import industries.angelic.uraltezauber.common.entity.EntityMagicFireball;
import industries.angelic.uraltezauber.common.spell.GreaterFireballStats;

/** Official 1.12 Greater Fireball launch behavior. */
public final class GreaterFireballBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.greater_fireball";
    private static final float INACCURACY = 1;
    private static final double LAUNCH_Y_OFFSET = 0.1;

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
        GreaterFireballStats stats = GreaterFireballStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        double y = context.hasCaster() ? context.getY() - LAUNCH_Y_OFFSET : context.getY();
        EntityLargeMagicFireball fireball = new EntityLargeMagicFireball(
            context.getWorld(),
            context.getOwner(),
            context.getX(),
            y,
            context.getZ(),
            stats);
        fireball.setThrowableHeading(
            context.getDirection().xCoord,
            context.getDirection().yCoord,
            context.getDirection().zCoord,
            calculateLaunchVelocity(stats.getRange()),
            INACCURACY);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(fireball);
        if (spawned) {
            SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
        }
        return spawned;
    }

    static float calculateLaunchVelocity(double range) {
        if (range <= 0 || !Double.isFinite(range)) {
            throw new IllegalArgumentException("range must be a positive finite number");
        }
        return (float) (range / EntityMagicFireball.SPELL_LIFETIME);
    }
}
