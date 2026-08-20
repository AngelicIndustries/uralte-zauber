package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/** Resolved and bounded placement values for one Cobwebs cast. */
public final class CobwebsStats {

    public static final double MAX_EFFECT_RADIUS = 16;
    private static final double RADIUS_PER_BLAST_LEVEL = 0.73;

    private final double effectRadius;
    private final int durationTicks;

    public static CobwebsStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        double baseRadius = profile.getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_RADIUS);
        double blastMultiplier = profile.getModifiers()
            .get(BuiltInSpellModifiers.BLAST_RADIUS);
        return new CobwebsStats(
            resolveRadius(baseRadius, blastMultiplier, GameplayConfig.blastIncreasePerLevel),
            profile.scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR));
    }

    static double resolveRadius(double baseRadius, double blastMultiplier, double increasePerLevel) {
        if (!Double.isFinite(baseRadius) || baseRadius < 0
            || !Double.isFinite(blastMultiplier)
            || blastMultiplier < 0
            || !Double.isFinite(increasePerLevel)
            || increasePerLevel < 0) {
            return Double.NaN;
        }
        if (increasePerLevel == 0) {
            return blastMultiplier == 1 ? baseRadius : Double.NaN;
        }
        double inferredLevels = (blastMultiplier - 1) / increasePerLevel;
        if (!Double.isFinite(inferredLevels) || inferredLevels + 0.5 < Integer.MIN_VALUE
            || inferredLevels + 0.5 > Integer.MAX_VALUE) {
            return Double.NaN;
        }
        int blastUpgradeCount = (int) (inferredLevels + 0.5);
        return (baseRadius + RADIUS_PER_BLAST_LEVEL * blastUpgradeCount) * blastMultiplier;
    }

    public boolean isSupported() {
        return effectRadius >= 0 && effectRadius <= MAX_EFFECT_RADIUS
            && Double.isFinite(effectRadius)
            && durationTicks > 0;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public int getDurationTicks() {
        return durationTicks;
    }

    CobwebsStats(double effectRadius, int durationTicks) {
        this.effectRadius = effectRadius;
        this.durationTicks = durationTicks;
    }
}
