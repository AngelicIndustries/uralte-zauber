package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;

import industries.angelic.uraltezauber.api.artefact.ArtefactAccess;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.entity.EntityTimeBubble;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.TimeAcceleration;
import industries.angelic.uraltezauber.common.spell.TimeDilation;

public class TimeBubbleBehavior implements SpellBehavior {

    private final boolean fast;

    protected TimeBubbleBehavior(boolean fast) {
        this.fast = fast;
    }

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return origin.getCaster() instanceof EntityPlayer;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return supportsOrigin(origin) && source != SpellCastSource.NPC && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!supportsOrigin(context.getOrigin())) return false;
        var profile = context.getProfile();
        var properties = profile.getDefinition()
            .getBaseProperties();
        double radius = profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        int ticks = properties.contains(BuiltInSpellProperties.DURATION) ? profile.base(BuiltInSpellProperties.DURATION)
            : properties.getOrDefault(BuiltInSpellProperties.SLOW_TIME_DURATION, 300);
        int duration = (int) Math.min(
            72000,
            ticks * profile.getModifiers()
                .get(BuiltInSpellModifiers.DURATION));
        double potency = profile.getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 16 || duration <= 0) return false;
        var caster = context.requireCaster();
        float rate;
        if (fast) {
            double extra = properties.contains(BuiltInSpellProperties.EXTRA_TICKS)
                ? profile.base(BuiltInSpellProperties.EXTRA_TICKS)
                : 1;
            rate = 1 + TimeAcceleration.extraTicks(potency, extra);
            if (rate <= 1) return false;
        } else {
            int strength = properties.contains(BuiltInSpellProperties.SLOW_TIME_STRENGTH)
                ? profile.base(BuiltInSpellProperties.SLOW_TIME_STRENGTH)
                : 0;
            rate = 1F / TimeDilation.intervalFor((int) Math.max(0, strength + potency - 1));
        }
        // A Peculiar Pocketwatch stops time instead of slowing it
        if (!fast && caster instanceof EntityPlayer player && ArtefactAccess.isActive(player, ModItems.CHARM_STOP_TIME))
            rate = 0;
        var bubble = new EntityTimeBubble(context.getWorld());
        // Snapshot the player's body centre. This remains a placed field, not an aura following them.
        bubble.initialize(
            context.getOwner(),
            caster.posX,
            (caster.boundingBox.minY + caster.boundingBox.maxY) * .5,
            caster.posZ,
            duration,
            radius,
            rate,
            0);
        if (!context.getWorld()
            .spawnEntityInWorld(bubble)) return false;
        // Recasting relocates this owner's field instead of stacking multipliers/cost.
        for (Object value : context.getWorld().loadedEntityList) {
            if (value instanceof EntityTimeBubble previous && previous != bubble
                && previous.accelerated() == fast
                && previous.getSpellOwnerId()
                    .equals(bubble.getSpellOwnerId()))
                previous.setDead();
        }
        SpellBehaviorEffects
            .playSound(context, fast ? "uraltezauber:spell.speed_time.start" : "uraltezauber:spell.slow_time", 1, 1);
        return true;
    }
}
