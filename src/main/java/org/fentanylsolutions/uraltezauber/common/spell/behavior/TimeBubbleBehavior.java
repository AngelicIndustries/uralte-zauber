package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityTimeBubble;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.TimeAcceleration;
import org.fentanylsolutions.uraltezauber.common.spell.TimeDilation;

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
        int duration = (int) Math.min(
            72000,
            properties.getOrDefault(
                BuiltInSpellProperties.DURATION,
                properties.getOrDefault(BuiltInSpellProperties.SLOW_TIME_DURATION, 300))
                * profile.getModifiers()
                    .get(BuiltInSpellModifiers.DURATION));
        double potency = profile.getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 16 || duration <= 0) return false;
        var caster = context.requireCaster();
        float rate = fast
            ? 1 + TimeAcceleration.extraTicks(potency, properties.getOrDefault(BuiltInSpellProperties.EXTRA_TICKS, 1D))
            : 1F / TimeDilation.intervalFor(
                (int) Math.max(0, properties.getOrDefault(BuiltInSpellProperties.SLOW_TIME_STRENGTH, 0) + potency - 1));
        if (fast && rate <= 1) return false;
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
