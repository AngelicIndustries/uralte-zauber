package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WandCastingAnimationsTest {

    @Test
    public void chargedOneShotReturnsToNormalPoseWhileAwaitingRelease() {
        assertFalse(WandCastingAnimations.shouldUseCastingPose(true, false, true));
    }

    @Test
    public void chargingAndContinuousCastsKeepTheirCastingPoses() {
        assertTrue(WandCastingAnimations.shouldUseCastingPose(true, false, false));
        assertTrue(WandCastingAnimations.shouldUseCastingPose(true, true, false));
        assertTrue(WandCastingAnimations.shouldUseCastingPose(true, true, true));
    }

    @Test
    public void idleWandUsesNormalPose() {
        assertFalse(WandCastingAnimations.shouldUseCastingPose(false, false, false));
    }
}
