package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;

/** Resolved and bounded values stored by one Blizzard construct. */
public final class BlizzardStats {

    public static final double BASE_DAMAGE = 1;

    private static final int MAX_DURATION = 20 * 60 * 60;
    private static final double MAX_RANGE = 1024;
    private static final double MAX_EFFECT_RADIUS = 64;

    private final int duration;
    private final double range;
    private final double effectRadius;
    private final double damage;

    public static BlizzardStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new BlizzardStats(
            profile.scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR),
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            BASE_DAMAGE * profile.getModifiers()
                .get(BuiltInSpellModifiers.POTENCY));
    }

    BlizzardStats(int duration, double range, double effectRadius, double damage) {
        this.duration = duration;
        this.range = range;
        this.effectRadius = effectRadius;
        this.damage = damage;
    }

    public int getDuration() {
        return duration;
    }

    public double getRange() {
        return range;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public double getDamage() {
        return damage;
    }

    public boolean isSupported() {
        return duration > 0 && duration <= MAX_DURATION
            && range > 0
            && range <= MAX_RANGE
            && Double.isFinite(range)
            && effectRadius > 0
            && effectRadius <= MAX_EFFECT_RADIUS
            && Double.isFinite(effectRadius)
            && damage >= 0
            && damage <= Float.MAX_VALUE
            && Double.isFinite(damage);
    }
}
