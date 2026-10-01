package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import org.junit.Test;

public class ParalysisBehaviorTest {

    @Test
    public void playerDurationUsesConfiguredMultiplierAndBoundsInvalidProfiles() {
        assertEquals(100, ParalysisBehavior.duration(100, .5, false));
        assertEquals(50, ParalysisBehavior.duration(100, .5, true));
        assertEquals(75, ParalysisBehavior.duration(150, .5, true));
        assertEquals(0, ParalysisBehavior.duration(Double.NaN, .5, true));
        assertEquals(72000, ParalysisBehavior.duration(1e9, .5, false));
    }
}
