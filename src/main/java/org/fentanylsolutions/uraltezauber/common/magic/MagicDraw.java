package org.fentanylsolutions.uraltezauber.common.magic;

import com.github.bsideup.jabel.Desugar;

/**
 * The arithmetic of drawing on a mage's reserve, kept free of the world so it can be tested alone. The reserve is fuel;
 * outflow is the mana a tick a mage can channel out, and the share of it a draw takes, its load, is what tires them.
 */
public final class MagicDraw {

    /** Below this, an affinity is treated as this, so that no element is wholly out of reach. */
    public static final double MIN_AFFINITY = 0.05;

    /**
     * How hard drawing is on the body: stamina a tick at full outflow, and for each further outflow's worth; and the
     * share of the full cost that grows evenly with the load, the rest growing with its cube.
     */
    @Desugar
    public record Exertion(double atFull, double perExtra, double linearShare) {}

    /**
     * One draw: the mana it needed after affinity, the part the reserve covered, its load (the share of the mage's
     * outflow it took each tick, 1 at the most they can channel), the stamina it costs, and what it needed beyond
     * what could be covered.
     */
    @Desugar
    public record Result(double need, double covered, double load, double staminaDrain, double shortfall) {

        public boolean covers() {
            return shortfall <= 1.0E-9;
        }
    }

    /**
     * A cast drawn over {@code ticks}. Pushing past the outflow only tires the mage harder, without end; but mana only
     * comes from the reserve, so a cast it cannot cover, one with a shortfall, is not cast at all.
     */
    public static Result cast(double baseCost, double affinity, double reserve, double outflow, int ticks,
        double mentalMultiplier, Exertion exertion) {
        int spread = Math.max(1, ticks);
        double need = need(baseCost, affinity);
        double covered = Math.max(0, Math.min(need, reserve));
        double load = need / (Math.max(1.0E-9, outflow) * spread);
        double drain = spread * exertion(load, exertion) * mentalMultiplier;
        return new Result(need, covered, load, drain, need - covered);
    }

    /**
     * A blow met in a single tick. No more than the outflow can meet it, nor more than the reserve holds; each mana
     * short of it costs {@code shortfallStamina}, and the barrier gives way.
     */
    public static Result block(double force, double affinity, double reserve, double outflow, double mentalMultiplier,
        Exertion exertion, double shortfallStamina) {
        double need = need(force, affinity);
        double limit = Math.max(1.0E-9, outflow);
        double covered = Math.max(0, Math.min(need, Math.min(reserve, limit)));
        double load = covered / limit, shortfall = need - covered;
        double drain = exertion(load, exertion) * mentalMultiplier + shortfall * shortfallStamina;
        return new Result(need, covered, load, drain, shortfall);
    }

    /** Mana a draw of {@code baseCost} needs of a mage with this affinity. */
    public static double need(double baseCost, double affinity) {
        return Math.max(0, baseCost) / Math.max(MIN_AFFINITY, affinity);
    }

    /**
     * Stamina one tick of drawing at {@code load} costs: little for a light draw, steeply more towards the outflow, and
     * past it a steady, heavy toll for each further outflow's worth.
     */
    public static double exertion(double load, Exertion exertion) {
        double x = Math.max(0, load);
        double linear = Math.max(0, Math.min(1, exertion.linearShare()));
        if (x <= 1) return exertion.atFull() * (linear * x + (1 - linear) * x * x * x);
        return exertion.atFull() + exertion.perExtra() * (x - 1);
    }

    /** By how many times the mage's inflow {@code pressure} exceeds it; 0 while they can take it all in. */
    public static double overpressure(double pressure, double inflow) {
        return Math.max(0, pressure - inflow) / Math.max(1.0E-9, inflow);
    }

    /** 1 at full mental health, rising to {@code 1 + strain} at none. */
    public static double mentalMultiplier(double mental, double max, double strain) {
        double lack = max <= 0 ? 1 : clamp01(1 - mental / max);
        return 1 + strain * lack * lack;
    }

    /**
     * The chance a spell misfires: its own instability, raised by how hard it strains its caster (already weighted) and
     * by a strained mind, lowered by affinity.
     */
    public static double instability(double base, double strain, double mentalMultiplier, double affinity) {
        return clamp01(base * (1 + Math.max(0, strain)) * mentalMultiplier / Math.max(MIN_AFFINITY, affinity));
    }

    static double clamp01(double value) {
        return value < 0 ? 0 : value > 1 ? 1 : value;
    }

    private MagicDraw() {}
}
