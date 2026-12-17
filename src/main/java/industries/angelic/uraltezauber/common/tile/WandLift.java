package industries.angelic.uraltezauber.common.tile;

/** Client animation independent of payment. Interruptions and restarts begin at the current pose. */
final class WandLift {

    static final int RISE = 16, FALL = 20;
    private boolean lifting;
    private int ticks = FALL;
    private float start, startGather;
    private float previousGather, gather;

    void tick(boolean working, float progress) {
        if (lifting != working) {
            start = height(1);
            startGather = gather;
            ticks = 0;
            lifting = working;
        }
        ticks = Math.min(ticks + 1, (lifting ? RISE : FALL) + 1);
        previousGather = gather;
        float target = working ? smooth((progress - .56F) / .44F) : 0;
        // During a late interruption the pieces drift apart as they descend.
        gather = Math.max(target, startGather * (1 - ease(1)));
    }

    private float ease(float partial) {
        return smooth((ticks - 1 + partial) / (lifting ? RISE : FALL));
    }

    float height(float partial) {
        float t = ease(partial);
        return lifting ? start + (1 - start) * t : start * (1 - t);
    }

    float gather(float partial) {
        return previousGather + (gather - previousGather) * partial;
    }

    private static float smooth(float value) {
        float t = Math.max(0, Math.min(1, value));
        return t * t * t * (10 + t * (6 * t - 15));
    }
}
