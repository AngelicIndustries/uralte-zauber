package industries.angelic.uraltezauber.client.render;

import static org.junit.Assert.*;

import org.junit.Test;

public class SpeedTimeCometsTest {

    @Test
    public void fasterFieldsStretchTrailsWithoutJoiningThemIntoRings() {
        assertEquals(1, SpeedTimeComets.trailScale(1), 0);
        assertTrue(SpeedTimeComets.trailScale(2) > 1);
        assertTrue(SpeedTimeComets.trailScale(4) > SpeedTimeComets.trailScale(2));
        for (int i = 0; i < SpeedTimeComets.COMET_COUNT; i++) {
            var orbit = new SpeedTimeComets.Orbit(i);
            assertTrue(orbit.tail * SpeedTimeComets.trailScale(5) < Math.PI);
        }
    }

    @Test
    public void denseHorizontalOrbitsStayOnTheShellAndMoveContinuouslyAcrossAFullTurn() {
        double[] point = new double[3], next = new double[3];
        for (int index = 0; index < SpeedTimeComets.COMET_COUNT; index++) {
            var orbit = new SpeedTimeComets.Orbit(index);
            for (int step = 0; step <= 24; step++) {
                double angle = step * Math.PI / 12;
                orbit.point(angle, point, 0);
                assertEquals(orbit.height, point[1], 0);
                assertEquals(1.004 * 1.004, point[0] * point[0] + point[1] * point[1] + point[2] * point[2], 1.0E-12);
                orbit.point(angle + .001 * orbit.speed, next, 0);
                double distance = 0;
                for (int axis = 0; axis < 3; axis++) distance += Math.pow(next[axis] - point[axis], 2);
                assertTrue(distance > 0 && distance < 1.0E-6);
            }
            orbit.point(0, point, 0);
            orbit.point(Math.PI * 2, next, 0);
            assertArrayEquals(point, next, 1.0E-12);
        }
    }
}
