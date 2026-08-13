package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.junit.Test;

public class WandCastingDiagnosticsTest {

    @Test
    public void recursiveBackhandPassKeepsOuterFirstPersonFrame() {
        assertTrue(FirstPersonHandFrameCapture.shouldReplace(CastingHand.MAIN_HAND, 42, 0.5F, 42, 0.5F));
        assertFalse(FirstPersonHandFrameCapture.shouldReplace(CastingHand.OFF_HAND, 42, 0.5F, 42, 0.5F));
        assertTrue(FirstPersonHandFrameCapture.shouldReplace(CastingHand.OFF_HAND, 43, 0.5F, 42, 0.5F));
        assertTrue(FirstPersonHandFrameCapture.shouldReplace(CastingHand.OFF_HAND, 42, 0.75F, 42, 0.5F));
    }
}
