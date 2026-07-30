package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ThunderboltBehaviorTest {

    @Test
    public void officialNoGravityRangeDeterminesLaunchVelocity() {
        assertEquals(1.5F, ThunderboltBehavior.calculateLaunchVelocity(12), 0);
        assertEquals(3, ThunderboltBehavior.calculateLaunchVelocity(24), 0);
    }
}
