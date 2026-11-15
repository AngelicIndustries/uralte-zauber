package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.Locale;

import org.fentanylsolutions.uraltezauber.config.MagicConfig;
import org.fentanylsolutions.uraltezauber.config.MagicStageConfig;

/**
 * Rough stages of a mage's growth, named after the spell tiers each can cast: what their reserve, outflow and inflow
 * might be, as {@link MagicStageConfig} sets them. A novice is a new player; the rest are guides for tuning, until
 * mages grow on their own.
 */
public enum MagicStage {

    NOVICE,
    APPRENTICE,
    ADVANCED,
    MASTER;

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static MagicStage fromSerializedName(String name) {
        for (MagicStage stage : values()) if (stage.getSerializedName()
            .equals(name)) return stage;
        return null;
    }

    public double capacity() {
        return switch (this) {
            case NOVICE -> MagicConfig.startingReserve;
            case APPRENTICE -> MagicStageConfig.apprenticeReserve;
            case ADVANCED -> MagicStageConfig.advancedReserve;
            case MASTER -> MagicStageConfig.masterReserve;
        };
    }

    public double outflow() {
        return switch (this) {
            case NOVICE -> MagicConfig.startingOutflow;
            case APPRENTICE -> MagicStageConfig.apprenticeOutflow;
            case ADVANCED -> MagicStageConfig.advancedOutflow;
            case MASTER -> MagicStageConfig.masterOutflow;
        };
    }

    public double inflow() {
        return switch (this) {
            case NOVICE -> MagicConfig.startingInflow;
            case APPRENTICE -> MagicStageConfig.apprenticeInflow;
            case ADVANCED -> MagicStageConfig.advancedInflow;
            case MASTER -> MagicStageConfig.masterInflow;
        };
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
