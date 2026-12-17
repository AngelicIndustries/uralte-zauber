package industries.angelic.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MagicLightSurfaceTest {

    @Test
    public void bothLightShadersArePackaged() {
        assertNotNull(getClass().getResource("/assets/uraltezauber/shaders/magic_light.vert"));
        assertNotNull(getClass().getResource("/assets/uraltezauber/shaders/magic_light.frag"));
    }

    @Test
    public void originalFanKeepsItsPlanesAndTurnsOneDegreePerTick() {
        double[][] rays = new double[30][4];
        int[] index = { 0 };
        TileEntityMagicLightRenderer.forEachRay(42, 0, (tilt, roll, start, end) -> {
            double width = Math.toDegrees(start - end);
            assertTrue(width >= 19.999 && width <= 29.001);
            rays[index[0]++] = new double[] { tilt, roll, start, end };
        });
        assertEquals(30, index[0]);
        index[0] = 0;
        TileEntityMagicLightRenderer.forEachRay(42, 20.5F, (tilt, roll, start, end) -> {
            double[] original = rays[index[0]++];
            assertEquals(original[0], tilt, 0);
            assertEquals(original[1], roll, 0);
            assertEquals(20.5, Math.toDegrees(start - original[2]), 1e-5);
            assertEquals(20.5, Math.toDegrees(end - original[3]), 1e-5);
        });
        assertEquals(30, index[0]);
    }

    @Test
    public void aFrameWithoutLightsDoesNotRedrawTheLastBatch() {
        try {
            MagicLightSurface.add(0, 1, 2, 1, 25, 45, 0);
            MagicLightSurface.add(-1, 5, 8, 0.5F, 42, 5, 0.7F);
            assertFalse(MagicLightSurface.isEmpty());
            MagicLightSurface.clear();
            assertTrue(MagicLightSurface.isEmpty());
            MagicLightSurface.draw(0); // No GL context needed for an empty pass.
            MagicLightSurface.add(3, 4, 5, 1, 0, 30, 0);
            assertFalse(MagicLightSurface.isEmpty());
        } finally {
            MagicLightSurface.clear();
        }
    }
}
