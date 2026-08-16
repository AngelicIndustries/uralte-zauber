package org.fentanylsolutions.uraltezauber.client.render;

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
}
