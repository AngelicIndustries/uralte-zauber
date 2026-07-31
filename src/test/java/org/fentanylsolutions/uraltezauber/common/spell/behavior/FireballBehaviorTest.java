package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FireballBehaviorTest {

    @Test
    public void launchVelocityCoversConfiguredRangeInOfficialLifetime() {
        assertEquals(1.25F, FireballBehavior.calculateLaunchVelocity(20), 0);
    }
}
