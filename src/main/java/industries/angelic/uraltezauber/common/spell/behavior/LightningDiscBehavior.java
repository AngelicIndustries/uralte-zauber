package industries.angelic.uraltezauber.common.spell.behavior;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.common.entity.EntityLightningDisc;
import industries.angelic.uraltezauber.common.spell.LightningDiscStats;

/** Original fast, no-gravity, seeking Lightning Disc projectile spell. */
public final class LightningDiscBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.lightning_disc";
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
        LightningDiscStats stats = LightningDiscStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        EntityLightningDisc disc = context.hasCaster()
            ? new EntityLightningDisc(context.getWorld(), context.requireCaster(), stats)
            : new EntityLightningDisc(
                context.getWorld(),
                context.getOwner(),
                context.getX(),
                context.getY(),
                context.getZ(),
                stats);
        disc.setThrowableHeading(
            context.getDirection().xCoord,
            context.getDirection().yCoord,
            context.getDirection().zCoord,
            calculateLaunchVelocity(stats.getRange()),
            INACCURACY);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(disc);
        if (spawned) {
            float pitch = 0.95F + 0.3F * (context.getWorld().rand.nextFloat() - 0.5F);
            SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, pitch);
        }
        return spawned;
    }

    static float calculateLaunchVelocity(double range) {
        if (range <= 0 || !Double.isFinite(range)) {
            throw new IllegalArgumentException("range must be a positive finite number");
        }
        return (float) (range / EntityLightningDisc.LIFETIME);
    }
}
