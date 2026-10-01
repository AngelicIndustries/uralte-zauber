package org.fentanylsolutions.uraltezauber.client.render;

/** Local presentation time: never replays partial ticks, rewinds on tracking updates, or catches up after pause. */
final class SpellAnimationClock {

    private long lastNanos;
    private boolean initialized;
    private boolean wasPaused;
    private double seconds;

    void frame(long now, boolean paused) {
        if (initialized && !paused && !wasPaused) {
            // A long render stall must not teleport an animated pattern forward either.
            seconds += Math.max(0, Math.min(.1, (now - lastNanos) * 1e-9));
        }
        lastNanos = now;
        wasPaused = paused;
        initialized = true;
    }

    float seconds() {
        return (float) seconds;
    }
}
