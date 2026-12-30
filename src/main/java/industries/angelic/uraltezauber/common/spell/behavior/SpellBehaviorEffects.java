package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.network.PacketCastCue;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;

/**
 * Shared audiovisual dispatch for entity and position-based spell origins.
 */
final class SpellBehaviorEffects {

    /** Resistance is an outcome of a cast, never a reason to refuse its target. */
    static void resisted(EntityLivingBase caster) {
        if (caster instanceof EntityPlayerMP player)
            UralteZauberNetwork.sendCastCue(player, PacketCastCue.Cue.RESISTED);
    }

    static boolean supportsDirectedCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.hasCaster() || source == SpellCastSource.DISPENSER
            || source == SpellCastSource.COMMAND
            || source == SpellCastSource.OTHER;
    }

    /** Only after the cast succeeds. Tracking a creature again later must not reopen its circle. */
    static void summoned(SpellCastContext context, List<? extends EntityLivingBase> creatures) {
        var profile = context.getProfile();
        var id = profile.getDefinition()
            .getId();
        double potency = profile.getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        for (var creature : creatures) {
            double radius = arrivalRadius(creature.width, potency, creatures.size());
            UralteZauberNetwork.sendSpellAreaEffect(
                id,
                creature.worldObj,
                creature.posX,
                creature.boundingBox.minY,
                creature.posZ,
                radius);
        }
    }

    static double arrivalRadius(double width, double potency, int count) {
        double base = .34 + .56 * Math.min(1.5, width);
        double strength = Math.max(0, Math.min(2.5, potency - 1));
        // Give single creatures room for a larger entrance. Keep neighbouring circles distinct in a swarm.
        return count == 1 ? base * (1 + .52 * strength) : Math.min(.74, base * (.83 + .12 * strength));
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
        if (modern != null) sound = industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets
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
