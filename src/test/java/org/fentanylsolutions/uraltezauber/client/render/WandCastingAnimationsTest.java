package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WandCastingAnimationsTest {

    @Test
    public void chargedOneShotReturnsToNormalPoseWhileAwaitingRelease() {
        assertFalse(WandCastingAnimations.shouldUseCastingPose(true, false, true, false));
    }

    @Test
    public void successfulChainLightningHoldsItsReleasePoseWhileTheArcIsVisible() {
        assertTrue(WandCastingAnimations.shouldUseCastingPose(true, false, true, true));
    }

    @Test
    public void chargingAndContinuousCastsKeepTheirCastingPoses() {
        assertTrue(WandCastingAnimations.shouldUseCastingPose(true, false, false, false));
        assertTrue(WandCastingAnimations.shouldUseCastingPose(true, true, false, false));
        assertTrue(WandCastingAnimations.shouldUseCastingPose(true, true, true, false));
    }

    @Test
    public void idleWandUsesNormalPose() {
        assertFalse(WandCastingAnimations.shouldUseCastingPose(false, false, false, false));
    }

    @Test
    public void chargeRaiseUsesAClampedSmoothCurve() {
        assertEquals(0, WandCastingAnimations.chargeRaise(-1), 0);
        assertEquals(0, WandCastingAnimations.chargeRaise(0), 0);
        assertEquals(0.05F, WandCastingAnimations.chargeRaise(0.5F), 0.0001F);
        assertEquals(0.1F, WandCastingAnimations.chargeRaise(1), 0.0001F);
        assertEquals(0.1F, WandCastingAnimations.chargeRaise(2), 0.0001F);
        assertTrue(WandCastingAnimations.chargeRaise(0.25F) < WandCastingAnimations.chargeRaise(0.5F));
        assertTrue(WandCastingAnimations.chargeRaise(0.5F) < WandCastingAnimations.chargeRaise(0.75F));
    }
}
