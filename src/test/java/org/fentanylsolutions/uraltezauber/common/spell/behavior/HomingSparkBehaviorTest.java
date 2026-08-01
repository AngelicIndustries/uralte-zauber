package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class HomingSparkBehaviorTest {

    @Test
    public void officialRangeProducesHalfBlockPerTickLaunchSpeed() {
        assertEquals(0.5F, HomingSparkBehavior.calculateLaunchVelocity(25), 0);
    }
}
