package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;

/** Resolved damage and bounded chain topology for one Chain Lightning cast. */
public final class ChainLightningStats {

    private static final double MAX_PRIMARY_RANGE = 1024;
    private static final double MAX_CHAIN_RANGE = 64;
    private static final int MAX_SECONDARY_TARGETS = 32;
    private static final int MAX_TERTIARY_TARGETS = 16;

    private final double primaryDamage;
    private final double secondaryDamage;
    private final double tertiaryDamage;
    private final double range;
    private final double secondaryRange;
    private final double tertiaryRange;
    private final int secondaryMaxTargets;
    private final int tertiaryMaxTargets;

    public static ChainLightningStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new ChainLightningStats(
            profile.scale(BuiltInSpellProperties.PRIMARY_DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.scale(BuiltInSpellProperties.SECONDARY_DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.scale(BuiltInSpellProperties.TERTIARY_DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.SECONDARY_RANGE),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.TERTIARY_RANGE),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.SECONDARY_MAX_TARGETS),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.TERTIARY_MAX_TARGETS));
    }

    ChainLightningStats(double primaryDamage, double secondaryDamage, double tertiaryDamage, double range,
        double secondaryRange, double tertiaryRange, int secondaryMaxTargets, int tertiaryMaxTargets) {
        this.primaryDamage = primaryDamage;
        this.secondaryDamage = secondaryDamage;
        this.tertiaryDamage = tertiaryDamage;
        this.range = range;
        this.secondaryRange = secondaryRange;
        this.tertiaryRange = tertiaryRange;
        this.secondaryMaxTargets = secondaryMaxTargets;
        this.tertiaryMaxTargets = tertiaryMaxTargets;
    }

    public boolean isSupported() {
        return validDamage(primaryDamage) && validDamage(secondaryDamage)
            && validDamage(tertiaryDamage)
            && validRange(range, MAX_PRIMARY_RANGE)
            && validRange(secondaryRange, MAX_CHAIN_RANGE)
            && validRange(tertiaryRange, MAX_CHAIN_RANGE)
            && secondaryMaxTargets >= 0
            && secondaryMaxTargets <= MAX_SECONDARY_TARGETS
            && tertiaryMaxTargets >= 0
            && tertiaryMaxTargets <= MAX_TERTIARY_TARGETS;
    }

    public double getPrimaryDamage() {
        return primaryDamage;
    }

    public double getSecondaryDamage() {
        return secondaryDamage;
    }

    public double getTertiaryDamage() {
        return tertiaryDamage;
    }

    public double getRange() {
        return range;
    }

    public double getSecondaryRange() {
        return secondaryRange;
    }

    public double getTertiaryRange() {
        return tertiaryRange;
    }

    public int getSecondaryMaxTargets() {
        return secondaryMaxTargets;
    }

    public int getTertiaryMaxTargets() {
        return tertiaryMaxTargets;
    }

    private static boolean validDamage(double damage) {
        return damage >= 0 && damage <= Float.MAX_VALUE && Double.isFinite(damage);
    }

    private static boolean validRange(double range, double maximum) {
        return range > 0 && range <= maximum && Double.isFinite(range);
    }
}
