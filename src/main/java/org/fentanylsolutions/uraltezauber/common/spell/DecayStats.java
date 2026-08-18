package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;

/** Resolved and bounded values stored by one cast of Decay. */
public final class DecayStats {

    private static final int MAX_DURATION = 20 * 60 * 60;
    private static final int MAX_EFFECT_DURATION = 20 * 60 * 60;
    private static final int MAX_ADDITIONAL_PATCHES = 256;
    private static final int MAX_HORIZONTAL_RANGE = 64;
    private static final int MAX_VERTICAL_RANGE = 128;

    private final int duration;
    private final int effectDuration;
    private final int additionalPatchCount;
    private final int horizontalRange;
    private final int verticalRange;

    public static DecayStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        int basePatchCount = profile.getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.DECAY_PATCHES_SPAWNED);
        double blastMultiplier = profile.getModifiers()
            .get(BuiltInSpellModifiers.BLAST_RADIUS);
        return new DecayStats(
            profile.scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION),
            floor(basePatchCount * blastMultiplier),
            floor(0.4 * basePatchCount * blastMultiplier),
            floor(6 * blastMultiplier));
    }

    DecayStats(int duration, int effectDuration, int additionalPatchCount, int horizontalRange, int verticalRange) {
        this.duration = duration;
        this.effectDuration = effectDuration;
        this.additionalPatchCount = additionalPatchCount;
        this.horizontalRange = horizontalRange;
        this.verticalRange = verticalRange;
    }

    public int getDuration() {
        return duration;
    }

    public int getEffectDuration() {
        return effectDuration;
    }

    public int getAdditionalPatchCount() {
        return additionalPatchCount;
    }

    public int getHorizontalRange() {
        return horizontalRange;
    }

    public int getVerticalRange() {
        return verticalRange;
    }

    public boolean isSupported() {
        return duration > 0 && duration <= MAX_DURATION
            && effectDuration > 0
            && effectDuration <= MAX_EFFECT_DURATION
            && additionalPatchCount >= 0
            && additionalPatchCount <= MAX_ADDITIONAL_PATCHES
            && horizontalRange >= 0
            && horizontalRange <= MAX_HORIZONTAL_RANGE
            && verticalRange >= 0
            && verticalRange <= MAX_VERTICAL_RANGE;
    }

    private static int floor(double value) {
        if (!Double.isFinite(value) || value < 0 || value > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return (int) value;
    }
}
