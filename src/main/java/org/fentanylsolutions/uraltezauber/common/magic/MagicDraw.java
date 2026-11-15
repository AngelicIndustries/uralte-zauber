package org.fentanylsolutions.uraltezauber.common.magic;

import com.github.bsideup.jabel.Desugar;

/**
 * The arithmetic of drawing on a mage's reserve, kept free of the world so it can be tested alone. Mana comes only from
 * the reserve. Outflux is the most a mage can push out each tick; a draw's load is the share of it each tick takes, and
 * a draw costs stamina in proportion to it.
 */
public final class MagicDraw {

    /** Below this, an affinity is treated as this, so that no element is wholly out of reach. */
    public static final double MIN_AFFINITY = 0.05;

    /**
     * One draw: the mana it needs, the part the reserve covers, its load (the share of the outflux each tick takes, at
     * most 1 for anything a mage can cast), the stamina it costs, and what it needs beyond what could be covered.
     */
    @Desugar
    public record Result(double need, double covered, double load, double staminaDrain, double shortfall) {

        public boolean covers() {
            return shortfall <= 1.0E-9;
        }

        /** Whether each tick of it fits within the outflux: anything more cannot be cast. */
        public boolean fits() {
            return load <= 1 + 1.0E-9;
        }
    }

    /**
     * A cast drawn over {@code ticks}, through an outflux its element's affinity has already widened. It costs
     * {@code staminaPerOutflux} stamina for each full outflux's worth of mana it draws.
     */
    public static Result cast(double cost, double reserve, double outflux, int ticks, double composureMultiplier,
        double staminaPerOutflux) {
        int spread = Math.max(1, ticks);
        double need = Math.max(0, cost), limit = Math.max(1.0E-9, outflux);
        double covered = Math.max(0, Math.min(need, reserve));
        double drain = staminaPerOutflux * need / limit * composureMultiplier;
        return new Result(need, covered, need / (limit * spread), drain, need - covered);
    }

    /**
     * A blow met in a single tick, with as much as the outflux and the reserve allow. What it meets costs stamina as a
     * cast would; each mana short of it costs {@code shortfallStamina} more, and the barrier gives way.
     */
    public static Result block(double force, double reserve, double outflux, double composureMultiplier,
        double staminaPerOutflux, double shortfallStamina) {
        double need = Math.max(0, force), limit = Math.max(1.0E-9, outflux);
        double covered = Math.max(0, Math.min(need, Math.min(reserve, limit)));
        double shortfall = need - covered;
        double drain = staminaPerOutflux * covered / limit * composureMultiplier + shortfall * shortfallStamina;
        return new Result(need, covered, covered / limit, drain, shortfall);
    }

    /** By how many times the mage's influx {@code pressure} exceeds it; 0 while they can take it all in. */
    public static double overpressure(double pressure, double influx) {
        return Math.max(0, pressure - influx) / Math.max(1.0E-9, influx);
    }

    /** 1 at full composure, rising to {@code 1 + strain} at none. */
    public static double composureMultiplier(double composure, double max, double strain) {
        double lack = max <= 0 ? 1 : clamp01(1 - composure / max);
        return 1 + strain * lack * lack;
    }

    /**
     * The chance a spell misfires: its own instability, raised by how hard it strains its caster (already weighted) and
     * by a strained mind, lowered by affinity.
     */
    public static double instability(double base, double strain, double composureMultiplier, double affinity) {
        return clamp01(base * (1 + Math.max(0, strain)) * composureMultiplier / Math.max(MIN_AFFINITY, affinity));
    }

    static double clamp01(double value) {
        return value < 0 ? 0 : value > 1 ? 1 : value;
    }

    private MagicDraw() {}
}
