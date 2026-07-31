package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FireboltBehaviorTest {

    @Test
    public void launchVelocityCoversConfiguredRangeInOfficialLifetime() {
        assertEquals(2.5F, FireboltBehavior.calculateLaunchVelocity(15), 0);
    }
}
