package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LightningDiscBehaviorTest {

    @Test
    public void officialRangeProducesOneBlockPerTickLaunchSpeed() {
        assertEquals(1, LightningDiscBehavior.calculateLaunchVelocity(30), 0);
    }
}
