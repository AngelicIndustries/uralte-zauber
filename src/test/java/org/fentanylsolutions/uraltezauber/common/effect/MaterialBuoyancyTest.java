package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.fentanylsolutions.uraltezauber.common.statue.StatueBuoyancy;
import org.junit.Test;

public class MaterialBuoyancyTest {

    @Test
    public void oakfleshSettlesAtSurfaceWithoutCrossingBackAndForth() {
        double error = 2;
        for (int tick = 0; tick < 180; tick++) {
            double step = MaterialBuoyancy.floatingVelocity(error);
            assertTrue(step >= 0 && step <= error);
            error -= step;
        }
        assertEquals(0, error, 1e-7);
        assertEquals(0, MaterialBuoyancy.floatingVelocity(0), 0);
        assertTrue(MaterialBuoyancy.floatingVelocity(-.02) < 0);
    }

    @Test
    public void iceSettlesSmoothlyAndKeepsBobbingAtSurface() {
        double y = -2, velocity = 0, low = 1, high = -1;
        for (int tick = 0; tick < 660; tick++) {
            double waterline = StatueBuoyancy.surfaceBob(tick, 0);
            velocity = velocity * .65 + MaterialBuoyancy.floatingVelocity(waterline - y) * .35;
            y += velocity;
            assertTrue(Math.abs(velocity) <= .075);
            if (tick > 440) {
                low = Math.min(low, y);
                high = Math.max(high, y);
                assertTrue(Math.abs(y) < .13);
                assertTrue(Math.abs(velocity) < .012);
            }
        }
        assertTrue(high - low > .15);
    }
}
