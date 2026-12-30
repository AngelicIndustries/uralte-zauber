package industries.angelic.uraltezauber.client.particle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import industries.angelic.uraltezauber.common.casting.SpellCasting;

public class DisintegrationBeamFXTest {

    @Test
    public void firstSettingWidensTheFlashAndHighPowerHasADistinctSilhouette() {
        float base = radiusAt(0);
        assertTrue(radiusAt(1) > base * 1.5);
        assertTrue(radiusAt(7) > base * 5);
        assertTrue(radiusAt(8) > base * 6);
        assertEquals(radiusAt(9), radiusAt(60), 0);
    }

    private static float radiusAt(int notch) {
        return DisintegrationBeamFX.radius((SpellCasting.rayScale(notch) - 1) * .5F);
    }
}
