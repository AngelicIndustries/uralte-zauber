package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;

/** Resolved Spark Bomb values shared by spell, item, and dispenser launches. */
public final class SparkBombStats {

    private static final double MAX_RANGE = 1024;
    private static final double MAX_EFFECT_RADIUS = 64;
    private static final int MAX_SECONDARY_TARGETS = 64;
    private static final double MAX_BLAST_MULTIPLIER = 16;

    private final double range;
    private final double directDamage;
    private final double effectRadius;
    private final int secondaryMaxTargets;
    private final double splashDamage;
    private final double blastMultiplier;

    public static SparkBombStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new SparkBombStats(
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.scale(BuiltInSpellProperties.DIRECT_DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.SECONDARY_MAX_TARGETS),
            profile.scale(BuiltInSpellProperties.SPLASH_DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.getModifiers()
                .get(BuiltInSpellModifiers.BLAST_RADIUS));
    }

    public static SparkBombStats base(SpellDefinition definition) {
        return resolve(ResolvedSpellProfile.resolve(definition, SpellModifiers.empty()));
    }

    private SparkBombStats(double range, double directDamage, double effectRadius, int secondaryMaxTargets,
        double splashDamage, double blastMultiplier) {
        this.range = range;
        this.directDamage = directDamage;
        this.effectRadius = effectRadius;
        this.secondaryMaxTargets = secondaryMaxTargets;
        this.splashDamage = splashDamage;
        this.blastMultiplier = blastMultiplier;
    }

    public double getRange() {
        return range;
    }

    public double getDirectDamage() {
        return directDamage;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public int getSecondaryMaxTargets() {
        return secondaryMaxTargets;
    }

    public double getSplashDamage() {
        return splashDamage;
    }

    public double getBlastMultiplier() {
        return blastMultiplier;
    }

    public boolean isSupported() {
        return range > 0 && range <= MAX_RANGE
            && directDamage <= Float.MAX_VALUE
            && effectRadius <= MAX_EFFECT_RADIUS
            && secondaryMaxTargets >= 0
            && secondaryMaxTargets <= MAX_SECONDARY_TARGETS
            && splashDamage <= Float.MAX_VALUE
            && blastMultiplier >= 0
            && blastMultiplier <= MAX_BLAST_MULTIPLIER
            && Double.isFinite(blastMultiplier);
    }
}
