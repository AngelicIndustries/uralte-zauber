package org.fentanylsolutions.uraltezauber.client.render;

import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;

final class FirstPersonHandFrameCapture {

    static boolean shouldReplace(CastingHand renderedHand, int tick, float partialTicks, int capturedTick,
        float capturedPartialTicks) {
        // Backhand renders the idle offhand by recursively entering ItemRenderer inside a mirrored matrix. Keep the
        // outer call's unmirrored hand frame so converting the live item matrix to world space retains that mirror.
        return renderedHand != CastingHand.OFF_HAND || tick != capturedTick
            || Float.compare(partialTicks, capturedPartialTicks) != 0;
    }

    private FirstPersonHandFrameCapture() {}
}
