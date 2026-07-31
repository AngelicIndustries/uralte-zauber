package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;

/** Resolved, bounded values used by a placed Frost Sigil. */
public final class FrostSigilStats {

    private static final double MAX_RANGE = 1024;
    private static final double MAX_EFFECT_RADIUS = 64;

    private final double range;
    private final double effectRadius;
    private final double damage;
    private final int effectDuration;
    private final int effectStrength;

    public static FrostSigilStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new FrostSigilStats(
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            profile.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
    }

    FrostSigilStats(double range, double effectRadius, double damage, int effectDuration, int effectStrength) {
        this.range = range;
        this.effectRadius = effectRadius;
        this.damage = damage;
        this.effectDuration = effectDuration;
        this.effectStrength = effectStrength;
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

    public int getEffectDuration() {
        return effectDuration;
    }

    public int getEffectStrength() {
        return effectStrength;
    }

    public boolean isSupported() {
        return range > 0 && range <= MAX_RANGE
            && Double.isFinite(range)
            && effectRadius > 0
            && effectRadius <= MAX_EFFECT_RADIUS
            && Double.isFinite(effectRadius)
            && damage >= 0
            && damage <= Float.MAX_VALUE
            && Double.isFinite(damage)
            && effectDuration >= 0
            && effectStrength >= 0;
    }
}
