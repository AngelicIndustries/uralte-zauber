package org.fentanylsolutions.uraltezauber.common.magic;

import com.github.bsideup.jabel.Desugar;

/** The arithmetic of drawing on a mage's reserve, kept free of the world so it can be tested alone. */
public final class MagicDraw {

    /** Below this, an affinity is treated as this, so that no element is wholly out of reach. */
    public static final double MIN_AFFINITY = 0.05;

    /**
     * One draw: the mana it needed after affinity, the part the reserve and throughput covered, how close it came to
     * either limit (0 to 1), the stamina it drains, and what it needed beyond them.
     */
    @Desugar
    public record Result(double need, double covered, double edge, double staminaDrain, double shortfall) {

        public boolean covers() {
            return shortfall <= 1.0E-9;
        }
    }

    public static Result compute(double baseCost, double affinity, double reserve, double capacity, double throughput,
        double mentalMultiplier, double staminaPerMana, double edgeStrain) {
        double a = Math.max(MIN_AFFINITY, affinity);
        double need = Math.max(0, baseCost) / a;
        double limit = Math.max(1.0E-9, throughput * a);
        double covered = Math.max(0, Math.min(need, Math.min(reserve, limit)));
        double after = reserve - covered;
        double edge = clamp01(Math.max(covered / limit, capacity <= 0 ? 1 : 1 - after / capacity));
        double drain = covered * staminaPerMana * edgeFactor(edge, edgeStrain) * mentalMultiplier;
        return new Result(need, covered, edge, drain, need - covered);
    }

    /** Stamina drain grows gently, then steeply as a draw nears the edge. */
    public static double edgeFactor(double edge, double strain) {
        double e = clamp01(edge);
        return 1 + strain * e * e * e;
    }

    /** 1 at full mental health, rising to {@code 1 + strain} at none. */
    public static double mentalMultiplier(double mental, double max, double strain) {
        double lack = max <= 0 ? 1 : clamp01(1 - mental / max);
        return 1 + strain * lack * lack;
    }

    /**
     * The chance a cast misfires: the spell's own instability, raised by shaping it past its tap default (0 to 1) and
     * by a strained mind, lowered by affinity.
     */
    public static double instability(double base, double shaping, double mentalMultiplier, double affinity) {
        return clamp01(base * (1 + 2 * clamp01(shaping)) * mentalMultiplier / Math.max(MIN_AFFINITY, affinity));
    }

    static double clamp01(double value) {
        return value < 0 ? 0 : value > 1 ? 1 : value;
    }

    private MagicDraw() {}
}
