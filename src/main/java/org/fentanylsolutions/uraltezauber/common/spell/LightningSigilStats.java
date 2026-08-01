package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;

/** Resolved, bounded values used by a placed Lightning Sigil. */
public final class LightningSigilStats {

    private static final double MAX_RANGE = 1024;
    private static final double MAX_EFFECT_RADIUS = 64;
    private static final double MAX_SECONDARY_RANGE = 64;
    private static final int MAX_SECONDARY_TARGETS = 64;

    private final double range;
    private final double effectRadius;
    private final double directDamage;
    private final double secondaryRange;
    private final int secondaryMaxTargets;
    private final double splashDamage;

    public static LightningSigilStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new LightningSigilStats(
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            profile.scale(BuiltInSpellProperties.DIRECT_DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.SECONDARY_RANGE),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.SECONDARY_MAX_TARGETS),
            profile.scale(BuiltInSpellProperties.SPLASH_DAMAGE, BuiltInSpellModifiers.POTENCY));
    }

    LightningSigilStats(double range, double effectRadius, double directDamage, double secondaryRange,
        int secondaryMaxTargets, double splashDamage) {
        this.range = range;
        this.effectRadius = effectRadius;
        this.directDamage = directDamage;
        this.secondaryRange = secondaryRange;
        this.secondaryMaxTargets = secondaryMaxTargets;
        this.splashDamage = splashDamage;
    }

    public double getRange() {
        return range;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public double getDirectDamage() {
        return directDamage;
    }

    public double getSecondaryRange() {
        return secondaryRange;
    }

    public int getSecondaryMaxTargets() {
        return secondaryMaxTargets;
    }

    public double getSplashDamage() {
        return splashDamage;
    }

    public boolean isSupported() {
        return range > 0 && range <= MAX_RANGE
            && Double.isFinite(range)
            && effectRadius > 0
            && effectRadius <= MAX_EFFECT_RADIUS
            && Double.isFinite(effectRadius)
            && directDamage >= 0
            && directDamage <= Float.MAX_VALUE
            && Double.isFinite(directDamage)
            && secondaryRange >= 0
            && secondaryRange <= MAX_SECONDARY_RANGE
            && Double.isFinite(secondaryRange)
            && secondaryMaxTargets >= 0
            && secondaryMaxTargets <= MAX_SECONDARY_TARGETS
            && splashDamage >= 0
            && splashDamage <= Float.MAX_VALUE
            && Double.isFinite(splashDamage);
    }
}
