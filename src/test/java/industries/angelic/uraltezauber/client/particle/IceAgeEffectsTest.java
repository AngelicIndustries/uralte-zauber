package industries.angelic.uraltezauber.client.particle;

import static org.junit.Assert.*;

import org.junit.Test;

public class IceAgeEffectsTest {

    @Test
    public void frostReachesTheEdgeWhileThereIsTimeForSnowToSettle() {
        for (double radius : new double[] { 1, 7, 11.23, 14, 32 }) {
            assertEquals(0, IceAgeEffects.arrival(0, radius), 0);
            double edge = IceAgeEffects.arrival(radius, radius);
            assertEquals(edge / 2, IceAgeEffects.arrival(radius / 2, radius), 1.e-6);
            assertTrue(edge > 0 && edge + 28 <= 40);
        }
    }

    @Test
    public void largerCastsKeepTheirDensityWithinTheParticleBudget() {
        for (int setting = 0; setting <= 2; setting++) {
            assertTrue(IceAgeEffects.samples(14, setting) >= 3 * IceAgeEffects.samples(7, setting));
            assertEquals(720 >> setting, IceAgeEffects.samples(32, setting));
        }
    }
}
