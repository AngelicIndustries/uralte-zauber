package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/** Values encoded into Sixth Sense's synchronized potion effect. */
public final class SixthSenseStats {

    private static final int MAX_AMPLIFIER = 127;
    private static final int MAX_DURATION = 20 * 60 * 60;

    private final int durationTicks;
    private final int rangeAmplifier;
    private final double effectRadius;

    public static SixthSenseStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        int duration = profile
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        double baseRadius = profile.getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_RADIUS);
        double rangeMultiplier = profile.getModifiers()
            .get(BuiltInSpellModifiers.RANGE);
        int amplifier = amplifierForMultiplier(rangeMultiplier, GameplayConfig.rangeIncreasePerLevel);
        return new SixthSenseStats(
            duration,
            amplifier,
            radiusForAmplifier(baseRadius, amplifier, GameplayConfig.rangeIncreasePerLevel));
    }

    static int amplifierForMultiplier(double multiplier, double increasePerLevel) {
        if (!Double.isFinite(multiplier) || multiplier < 1
            || !Double.isFinite(increasePerLevel)
            || increasePerLevel < 0) {
            return -1;
        }
        if (increasePerLevel == 0) {
            return multiplier == 1 ? 0 : -1;
        }
        double levels = (multiplier - 1) / increasePerLevel;
        if (!Double.isFinite(levels) || levels > MAX_AMPLIFIER + 1) {
            return -1;
        }
        int amplifier = (int) Math.floor(levels + 1.0E-6);
        return amplifier <= MAX_AMPLIFIER ? amplifier : -1;
    }

    public static double radiusForAmplifier(double baseRadius, int amplifier, double increasePerLevel) {
        if (!Double.isFinite(baseRadius) || baseRadius < 0
            || amplifier < 0
            || !Double.isFinite(increasePerLevel)
            || increasePerLevel < 0) {
            return Double.NaN;
        }
        return baseRadius * (1 + amplifier * increasePerLevel);
    }

    public boolean isSupported() {
        return durationTicks > 0 && durationTicks <= MAX_DURATION
            && rangeAmplifier >= 0
            && effectRadius > 0
            && Double.isFinite(effectRadius);
    }

    public int getDurationTicks() {
        return durationTicks;
    }

    public int getRangeAmplifier() {
        return rangeAmplifier;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    private SixthSenseStats(int durationTicks, int rangeAmplifier, double effectRadius) {
        this.durationTicks = durationTicks;
        this.rangeAmplifier = rangeAmplifier;
        this.effectRadius = effectRadius;
    }
}
