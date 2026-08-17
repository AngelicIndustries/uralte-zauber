package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DarknessOrbBehaviorTest {

    @Test
    public void officialRangeProducesHalfBlockPerTickLaunchSpeed() {
        assertEquals(0.5F, DarknessOrbBehavior.calculateLaunchVelocity(30), 0);
    }
}
