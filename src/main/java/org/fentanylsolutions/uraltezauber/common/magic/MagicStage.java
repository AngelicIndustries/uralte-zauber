package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.Locale;

import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/**
 * Rough stages of a mage's growth, named after the spell tiers each can cast: what their reserve, outflow and inflow
 * might be. A novice is a new player; the rest are guides for tuning, until mages grow on their own.
 */
public enum MagicStage {

    NOVICE(-1, -1, -1),
    APPRENTICE(300, 30, 0.3),
    ADVANCED(800, 80, 1),
    MASTER(2000, 150, 3);

    private final double capacity, outflow, inflow;

    MagicStage(double capacity, double outflow, double inflow) {
        this.capacity = capacity;
        this.outflow = outflow;
        this.inflow = inflow;
    }

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static MagicStage fromSerializedName(String name) {
        for (MagicStage stage : values()) if (stage.getSerializedName()
            .equals(name)) return stage;
        return null;
    }

    public double capacity() {
        return this == NOVICE ? MagicConfig.startingReserve : capacity;
    }

    public double outflow() {
        return this == NOVICE ? MagicConfig.startingOutflow : outflow;
    }

    public double inflow() {
        return this == NOVICE ? MagicConfig.startingInflow : inflow;
    }

    /** Gives the mage this stage's reserve, outflow and inflow, with a full reserve and full stamina. */
    public void apply(MagicStats stats) {
        stats.setCapacity(capacity());
        stats.setReserve(capacity());
        stats.setOutflow(outflow());
        stats.setInflow(inflow());
        stats.setStamina(stats.getMaxStamina());
    }

    /** Whether the mage is at this stage's reserve, outflow and inflow. */
    public boolean matches(MagicStats stats) {
        return close(stats.getCapacity(), capacity()) && close(stats.getOutflow(), outflow())
            && close(stats.getInflow(), inflow());
    }

    private static boolean close(double a, double b) {
        return Math.abs(a - b) <= 1.0E-6 * Math.max(1, Math.abs(b));
    }
}
