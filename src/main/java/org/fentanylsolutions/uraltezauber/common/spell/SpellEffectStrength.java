package org.fentanylsolutions.uraltezauber.common.spell;

/** Shared official potency-to-potion-amplifier conversion. */
public final class SpellEffectStrength {

    private static final double POTENCY_PER_LEVEL = 0.4;

    /**
     * Matches Wizardry's standard bonus: ordinary novice/apprentice potency
     * adds no level, while the usual advanced/master elemental bonuses add one.
     */
    public static int standardBonusAmplifier(double potencyMultiplier) {
        if (!Double.isFinite(potencyMultiplier) || potencyMultiplier < 0) {
            throw new IllegalArgumentException("potencyMultiplier must be a non-negative finite number");
        }
        return (int) ((potencyMultiplier - 1) / POTENCY_PER_LEVEL);
    }

    public static int applyStandardBonus(int baseAmplifier, double potencyMultiplier) {
        if (baseAmplifier < 0) {
            throw new IllegalArgumentException("baseAmplifier must be non-negative");
        }
        return Math.max(0, baseAmplifier + standardBonusAmplifier(potencyMultiplier));
    }

    private SpellEffectStrength() {}
}
