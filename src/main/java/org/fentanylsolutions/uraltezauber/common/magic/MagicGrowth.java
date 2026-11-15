package org.fentanylsolutions.uraltezauber.common.magic;

import org.fentanylsolutions.uraltezauber.config.MagicKnobsConfig;
import org.fentanylsolutions.uraltezauber.config.MagicProgressionConfig;

/**
 * The arithmetic of a mage's growth, kept free of the world so it can be tested alone: the ceilings of each stage, and
 * how the foci of their breakthroughs lean them.
 */
public final class MagicGrowth {

    /** Stages: a novice, then the three breakthroughs to apprentice, advanced and master. */
    public static final int STAGES = 4;

    /**
     * A stat after a night's rest: a share of the way to its ceiling, scaled by how much of a full day's training it
     * had. A stat at or above its ceiling stays as it is.
     */
    public static double grow(double value, double ceiling, double effort, double share) {
        if (value >= ceiling || effort <= 0) return value;
        return value + (ceiling - value) * Math.max(0, Math.min(1, share)) * Math.min(1, effort);
    }

    /** What a draw at this load trains outflux by: its load above the training load. */
    public static double outfluxTraining(double load) {
        return Math.max(0, load - MagicProgressionConfig.trainingLoad);
    }

    /**
     * The most outflux a mage of this stage can train to, raised by each Projective focus and lowered by each
     * Receptive one, times the outflux knob.
     */
    public static double outfluxCeiling(int stage, int projective, int receptive) {
        double base = switch (clampStage(stage)) {
            case 0 -> MagicProgressionConfig.noviceOutfluxCeiling;
            case 1 -> MagicProgressionConfig.apprenticeOutfluxCeiling;
            case 2 -> MagicProgressionConfig.advancedOutfluxCeiling;
            default -> MagicProgressionConfig.masterOutfluxCeiling;
        };
        return base * Math.pow(MagicProgressionConfig.outfluxFocusFactor, projective - receptive)
            * MagicKnobsConfig.outflux;
    }

    /**
     * The most influx a mage of this stage can train to, raised by each Receptive focus, lowered by each Projective,
     * times the influx knob.
     */
    public static double influxCeiling(int stage, int projective, int receptive) {
        double base = switch (clampStage(stage)) {
            case 0 -> MagicProgressionConfig.noviceInfluxCeiling;
            case 1 -> MagicProgressionConfig.apprenticeInfluxCeiling;
            case 2 -> MagicProgressionConfig.advancedInfluxCeiling;
            default -> MagicProgressionConfig.masterInfluxCeiling;
        };
        return base * Math.pow(MagicProgressionConfig.influxFocusFactor, receptive - projective)
            * MagicKnobsConfig.influx;
    }

    /**
     * The deepest reserve a mage of this stage can train to, deepened by each Reservoir focus, times the reserve knob.
     */
    public static double reserveCeiling(int stage, int reservoirs) {
        double base = switch (clampStage(stage)) {
            case 0 -> MagicProgressionConfig.noviceReserveCeiling;
            case 1 -> MagicProgressionConfig.apprenticeReserveCeiling;
            case 2 -> MagicProgressionConfig.advancedReserveCeiling;
            default -> MagicProgressionConfig.masterReserveCeiling;
        };
        return base * (1 + MagicProgressionConfig.reservoirShare * Math.max(0, reservoirs)) * MagicKnobsConfig.reserve;
    }

    /**
     * An element's affinity ceiling at this stage, for a mage whose breakthroughs focused on these elements, as many
     * times each as {@code foci} counts.
     */
    public static double affinityCeiling(int stage, MagicElement element, int[] foci) {
        return switch (clampStage(stage)) {
            case 0 -> lean(
                MagicProgressionConfig.noviceAffinityBase,
                MagicProgressionConfig.noviceAffinitySpread,
                element,
                foci);
            case 1 -> lean(
                MagicProgressionConfig.apprenticeAffinityBase,
                MagicProgressionConfig.apprenticeAffinitySpread,
                element,
                foci);
            case 2 -> lean(
                MagicProgressionConfig.advancedAffinityBase,
                MagicProgressionConfig.advancedAffinitySpread,
                element,
                foci);
            default -> lean(
                MagicProgressionConfig.masterAffinityBase,
                MagicProgressionConfig.masterAffinitySpread,
                element,
                foci);
        };
    }

    /**
     * A ceiling leaned on the globe. The ring elements a mage focused on pull their centre towards them: a ring element
     * rises by {@code spread} times how far the centre lies its way, its rival falls as far, and its allies keep the
     * base. Lys rises by its share of the foci. Nebel is not for players and keeps the base.
     */
    static double lean(double base, double spread, MagicElement element, int[] foci) {
        int total = 0;
        double x = 0, z = 0;
        for (MagicElement focus : MagicElement.values()) {
            int count = Math.max(0, foci[focus.ordinal()]);
            total += count;
            x += count * focus.ringX();
            z += count * focus.ringZ();
        }
        if (total == 0 || element == MagicElement.NEBEL) return base;
        if (element == MagicElement.LYS) return base + spread * foci[MagicElement.LYS.ordinal()] / total;
        return base + spread * (x * element.ringX() + z * element.ringZ()) / total;
    }

    static int clampStage(int stage) {
        return Math.max(0, Math.min(STAGES - 1, stage));
    }

    private MagicGrowth() {}
}
