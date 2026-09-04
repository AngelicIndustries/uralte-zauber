package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.common.entity.EntityForceOrb;
import org.fentanylsolutions.uraltezauber.common.spell.ForceOrbStats;

/** Official Force Orb launch behavior for every directed casting source. */
public final class ForceOrbBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.force_orb";
    private static final float CAST_SOUND_VOLUME = 0.5F;
    private static final float CAST_SOUND_PITCH = 0.4F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.2F;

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
        ForceOrbStats stats = ForceOrbStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        EntityForceOrb orb = context.hasCaster()
            ? new EntityForceOrb(context.getWorld(), context.requireCaster(), stats)
            : new EntityForceOrb(
                context.getWorld(),
                context.getOwner(),
                context.getX(),
                context.getY(),
                context.getZ(),
                context.getDirection(),
                stats);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(orb);
        if (spawned) {
            float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
            SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
        }
        return spawned;
    }
}
