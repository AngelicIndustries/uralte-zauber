package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class GreaterFireballBehaviorTest {

    @Test
    public void launchVelocityCoversConfiguredRangeInOfficialLifetime() {
        assertEquals(1.25F, GreaterFireballBehavior.calculateLaunchVelocity(20), 0);
    }
}
