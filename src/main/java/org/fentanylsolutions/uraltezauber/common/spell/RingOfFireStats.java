package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;

/** Resolved, bounded values stored by one Ring of Fire construct. */
public final class RingOfFireStats {

    private static final int MAX_DURATION = 20 * 60 * 60;
    private static final double MAX_EFFECT_RADIUS = 64;

    private final int duration;
    private final double effectRadius;
    private final double damage;
    private final int burnDuration;

    public static RingOfFireStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new RingOfFireStats(
            profile.scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR),
            profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            profile.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.BURN_DURATION));
    }

    RingOfFireStats(int duration, double effectRadius, double damage, int burnDuration) {
        this.duration = duration;
        this.effectRadius = effectRadius;
        this.damage = damage;
        this.burnDuration = burnDuration;
    }

    public int getDuration() {
        return duration;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public double getDamage() {
        return damage;
    }

    public int getBurnDuration() {
        return burnDuration;
    }

    public boolean isSupported() {
        return duration > 0 && duration <= MAX_DURATION
            && effectRadius > 0
            && effectRadius <= MAX_EFFECT_RADIUS
            && Double.isFinite(effectRadius)
            && damage >= 0
            && damage <= Float.MAX_VALUE
            && Double.isFinite(damage)
            && burnDuration >= 0;
    }
}
