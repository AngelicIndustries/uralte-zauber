package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;

/**
 * Shared audiovisual dispatch for entity and position-based spell origins.
 */
final class SpellBehaviorEffects {

    static boolean supportsDirectedCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.hasCaster() || source == SpellCastSource.DISPENSER
            || source == SpellCastSource.COMMAND
            || source == SpellCastSource.OTHER;
    }

    static void playSound(SpellCastContext context, String sound, float volume, float pitch) {
        if (context.hasCaster()) {
            context.getWorld()
                .playSoundAtEntity(context.requireCaster(), sound, volume, pitch);
        } else {
            context.getWorld()
                .playSoundEffect(context.getX(), context.getY(), context.getZ(), sound, volume, pitch);
        }
    }

    private SpellBehaviorEffects() {}
}
