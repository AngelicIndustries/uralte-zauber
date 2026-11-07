package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.*;

import org.junit.Test;

public class ResurrectionTest {

    @Test
    public void potencyShortensWaitWithSafeBounds() {
        assertEquals(200, Resurrection.waitTicks(200, 1));
        assertEquals(100, Resurrection.waitTicks(200, 2));
        assertEquals(0, Resurrection.waitTicks(0, 1));
        assertEquals(Integer.MAX_VALUE, Resurrection.waitTicks(200, 0));
        assertEquals(Integer.MAX_VALUE, Resurrection.waitTicks(200, Double.NaN));
    }

    @Test
    public void deathWaitUsesWorldTimeNotRemovedEntityTicksAndSurvivesClockRewind() {
        var death = new Resurrection.Death(-1, 1000, 3, 64, 4, 90, 0, 64, null);
        assertFalse(death.ready(1200, 200));
        assertTrue(death.ready(1201, 200));
        assertFalse(death.ready(900, 200));
        assertEquals(25, death.distanceSq(0, 64, 0), 0);
    }
}
