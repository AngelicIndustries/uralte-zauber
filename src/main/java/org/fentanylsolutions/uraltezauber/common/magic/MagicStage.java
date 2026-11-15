package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.Locale;

import org.fentanylsolutions.uraltezauber.config.MagicConfig;
import org.fentanylsolutions.uraltezauber.config.MagicKnobsConfig;
import org.fentanylsolutions.uraltezauber.config.MagicStageConfig;

/**
 * Rough stages of a mage's growth, named after the spell tiers each can cast: what their reserve, outflux and influx
 * might be, as {@link MagicStageConfig} sets them, times their knobs. A novice is a new player; the rest are presets
 * for tuning.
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
        return MagicKnobsConfig.reserve * switch (this) {
            case NOVICE -> MagicConfig.startingReserve;
            case APPRENTICE -> MagicStageConfig.apprenticeReserve;
            case ADVANCED -> MagicStageConfig.advancedReserve;
            case MASTER -> MagicStageConfig.masterReserve;
        };
    }

    public double outflux() {
        return MagicKnobsConfig.outflux * switch (this) {
            case NOVICE -> MagicConfig.startingOutflux;
            case APPRENTICE -> MagicStageConfig.apprenticeOutflux;
            case ADVANCED -> MagicStageConfig.advancedOutflux;
            case MASTER -> MagicStageConfig.masterOutflux;
        };
    }

    public double influx() {
        return MagicKnobsConfig.influx * switch (this) {
            case NOVICE -> MagicConfig.startingInflux;
            case APPRENTICE -> MagicStageConfig.apprenticeInflux;
            case ADVANCED -> MagicStageConfig.advancedInflux;
            case MASTER -> MagicStageConfig.masterInflux;
        };
    }

    /**
     * Makes the mage one of this stage: its reserve, full, its outflux and influx, no foci, and full
     * stamina.
     */
    public void apply(MagicStats stats) {
        stats.setCapacity(capacity());
        stats.setReserve(capacity());
        stats.clearFoci();
        stats.setOutflux(outflux());
        stats.setInflux(influx());
        stats.setStamina(stats.getMaxStamina());
        stats.setStage(ordinal());
    }

    /** Whether the mage is at this stage, with its reserve and channel. */
    public boolean matches(MagicStats stats) {
        return stats.getStage() == ordinal() && close(stats.getCapacity(), capacity())
            && close(stats.getOutflux(), outflux())
            && close(stats.getInflux(), influx());
    }

    private static boolean close(double a, double b) {
        return Math.abs(a - b) <= 1.0E-6 * Math.max(1, Math.abs(b));
    }
}
