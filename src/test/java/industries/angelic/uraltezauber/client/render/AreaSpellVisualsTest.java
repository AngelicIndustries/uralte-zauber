package industries.angelic.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import industries.angelic.uraltezauber.client.particle.TornadoEffects;

public class AreaSpellVisualsTest {

    @Test
    public void flamesRiseWithRadiusAndMeetAtTheSeam() {
        for (int i = 0; i < 40; i++) {
            double a = i * .31;
            double weak = RenderRingOfFire.flameHeight(2.5, a, i);
            double strong = RenderRingOfFire.flameHeight(5, a, i);
            assertTrue(weak > 0 && strong > weak);
            assertEquals(strong, RenderRingOfFire.flameHeight(5, a + 2 * Math.PI, i), 1e-6);
            assertTrue(RenderRingOfFire.flameHeight(64, a, i) < 3);
        }
    }

    @Test
    public void funnelAndDebrisGrowFromTheSameFoot() {
        double base = TornadoEffects.width(2);
        double large = TornadoEffects.width(4);
        assertEquals(2 * base, large, 1e-6);
        assertTrue(TornadoEffects.height(large) > TornadoEffects.height(base));
        assertTrue(TornadoEffects.funnel(0) > 0 && TornadoEffects.funnel(1) > TornadoEffects.funnel(.5));
        assertEquals(TornadoEffects.width(12), TornadoEffects.width(64), 0);
    }
}
