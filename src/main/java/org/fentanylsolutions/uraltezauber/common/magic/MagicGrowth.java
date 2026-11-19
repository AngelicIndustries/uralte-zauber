package org.fentanylsolutions.uraltezauber.common.magic;

import org.fentanylsolutions.uraltezauber.config.MagicProgressionConfig;

/**
 * The arithmetic of a mage's growth, kept free of the world so it can be tested alone. Every stat follows one curve
 * from its novice value towards its master value: after {@code days} of full practice it stands at
 * {@code novice × (master / novice)^(days / (days + halfway))}. That is halfway there, counted in multiples, after
 * {@code halfway} days; the master value itself is never quite reached.
 */
public final class MagicGrowth {

    /** Where {@code days} of full practice take a stat from {@code novice} towards {@code master}. */
    public static double valueAt(double novice, double master, double days) {
        if (novice <= 0 || master <= novice) return novice;
        double halfway = halfway(), practised = Math.max(0, days);
        return novice * Math.pow(master / novice, practised / (practised + halfway));
    }

    /**
     * How many days of full practice a stat at {@code value} stands for: the inverse of {@link #valueAt}. A value
     * below the novice's stands for less than none; one at or past the master's, for endless practice.
     */
    public static double daysAt(double novice, double master, double value) {
        if (novice <= 0 || master <= novice || value <= 0) return 0;
        double share = Math.log(value / novice) / Math.log(master / novice);
        if (share >= 1) return Double.POSITIVE_INFINITY;
        return halfway() * share / (1 - share);
    }

    /**
     * A stat after a night that settles {@code practice}, the share of a full day's practice it had, at most one. A
     * stat at or past its master value stays as it is.
     */
    public static double grow(double value, double novice, double master, double practice) {
        if (practice <= 0 || novice <= 0 || master <= novice || value >= master) return value;
        double days = daysAt(novice, master, value) + Math.min(1, practice);
        double halfway = halfway();
        // Below the novice's value the days are negative, down to -halfway, and the same curve carries it up
        return novice * Math.pow(master / novice, days / (days + halfway));
    }

    /** What a draw at this load trains the channel by: its load above the training load. */
    public static double channelTraining(double load) {
        return Math.max(0, load - MagicProgressionConfig.trainingLoad);
    }

    private static double halfway() {
        return Math.max(0.01, MagicProgressionConfig.halfwayDays);
    }

    private MagicGrowth() {}
}
