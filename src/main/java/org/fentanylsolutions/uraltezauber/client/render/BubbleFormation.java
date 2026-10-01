package org.fentanylsolutions.uraltezauber.client.render;

/** Shared visual-only deployment. Collision bounds and spell simulation never depend on this scale. */
final class BubbleFormation {

    static float progress(float age) {
        return Math.max(0, Math.min(1, age / 20F));
    }

    static float radius(float progress) {
        // Zero velocity/acceleration at both ends: no pop at the centre or snap at full radius.
        double p = Math.max(0, Math.min(1, progress));
        return (float) (p * p * p * (p * (p * 6 - 15) + 10));
    }

    static float glow(float progress) {
        float opening = Math.min(1, progress / .15F);
        float settling = 1 - progress;
        return opening * opening * (3 - 2 * opening) * settling * settling;
    }

    static float opacity(float age, float remaining) {
        return Math.max(0, Math.min(1, Math.min(age / 4F, remaining / 10F)));
    }

    private BubbleFormation() {}
}
