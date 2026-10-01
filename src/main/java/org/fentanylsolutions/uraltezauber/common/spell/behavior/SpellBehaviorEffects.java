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
        String modern = switch (sound) {
            case "uraltezauber:spell.mark_sacrifice", "uraltezauber:spell.containment" -> "entity.elder_guardian.curse";
            case "uraltezauber:spell.arcane_lock" -> "entity.ender_eye.death";
            case "uraltezauber:spell.meteor", "uraltezauber:spell.hailstorm", "uraltezauber:spell.lightning_hammer", "uraltezauber:spell.arrow_rain" -> "entity.illusioner.prepare_blindness";
            case "uraltezauber:spell.summon_ice_giant", "uraltezauber:spell.summon_skeleton_legion", "uraltezauber:spell.vex_swarm" -> "entity.evoker.prepare_summon";
            case "uraltezauber:spell.black_hole" -> "entity.evoker.prepare_attack";
            case "uraltezauber:spell.decoy" -> "entity.illusioner.prepare_mirror";
            case "uraltezauber:spell.vanishing_box" -> "block.ender_chest.open";
            default -> null;
        };
        if (modern != null) sound = org.fentanylsolutions.uraltezauber.common.compat.etfuturum.EtFuturumAssets
            .soundOrFallback(modern, sound);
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
