package industries.angelic.uraltezauber.common.entity;

/** Shared cadence for Arrow Rain and Hailstorm. */
final class StormVolley {

    private StormVolley() {}

    static int count(double radius, int tick) {
        // Both storms also last longer as they widen. Grow with radius rather than area, from one shot at
        // two blocks to four at six. Spread fractional shots across ticks without saving an accumulator.
        double extra = Math.max(0, Math.min(3, (radius - 2) * .75));
        return 1 + (int) (Math.round(tick * extra) - Math.round((tick - 1.0) * extra));
    }
}
