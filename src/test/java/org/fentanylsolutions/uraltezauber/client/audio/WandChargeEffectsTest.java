package org.fentanylsolutions.uraltezauber.client.audio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WandChargeEffectsTest {

    @Test
    public void completedChargeCannotReplayWhenManaUpdatesResetItemUseTime() {
        assertTrue(WandChargeEffects.chargeProgress(5, 10, 0, false) > 0);
        assertEquals(0, WandChargeEffects.chargeProgress(5, 10, 0, true), 0);
        assertEquals(0, WandChargeEffects.chargeProgress(10, 10, 0, true), 0);
        assertTrue(WandChargeEffects.chargeProgress(5, 10, 0, false) > 0); // A fresh cast charges again.
    }

    @Test
    public void launchBobWaitsForChargeCompletion() {
        assertFalse(WandChargeEffects.shouldQueueLaunchBob(0, 10, false));
        assertFalse(WandChargeEffects.shouldQueueLaunchBob(9, 10, false));
        assertTrue(WandChargeEffects.shouldQueueLaunchBob(10, 10, false));
    }

    @Test
    public void serverCompletionAllowsOneTickOfTimingTolerance() {
        assertFalse(WandChargeEffects.shouldQueueLaunchBob(8, 10, true));
        assertTrue(WandChargeEffects.shouldQueueLaunchBob(9, 10, true));
        assertFalse(WandChargeEffects.shouldQueueLaunchBob(10, 0, true));
    }
}
