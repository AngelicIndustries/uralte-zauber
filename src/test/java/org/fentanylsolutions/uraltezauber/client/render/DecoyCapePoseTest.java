package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.*;

import org.junit.Test;

public class DecoyCapePoseTest {

    @Test
    public void capeLagIsIndependentOfWorldCoordinates() {
        for (double location : new double[] { -12000, 0, 8000 }) {
            assertEquals(location, DecoyCapePose.follow(location, location), 0);
            assertEquals(location + 0.05, DecoyCapePose.follow(location, location + 0.2), 0.000001);
        }
    }

    @Test
    public void stoppedCapeConvergesSmoothlyInsteadOfOscillating() {
        double chasing = 12000;
        double position = 12000.2;
        for (int tick = 0; tick < 20; tick++) {
            double next = DecoyCapePose.follow(chasing, position);
            assertTrue(next >= chasing && next <= position);
            chasing = next;
        }
        assertEquals(position, chasing, 0.001);
    }
}
