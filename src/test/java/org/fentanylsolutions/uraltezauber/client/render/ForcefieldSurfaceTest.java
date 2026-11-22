package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.*;

import org.junit.Test;

public class ForcefieldSurfaceTest {

    @Test
    public void cachedMaterialResourcesExist() {
        assertNotNull(getClass().getResource("/assets/uraltezauber/shaders/forcefield.vert"));
        assertNotNull(getClass().getResource("/assets/uraltezauber/shaders/forcefield.frag"));
        assertNotNull(getClass().getResource("/assets/uraltezauber/shaders/forcefield_refract.frag"));
    }

    @Test
    public void theEyeIsInsideWhenTheScaledCentreIsNearerThanTheRadius() {
        // Scaled by 3, centred 2 blocks ahead: inside. Then 4 blocks ahead: outside.
        float[] modelView = { 3, 0, 0, 0, 0, 3, 0, 0, 0, 0, 3, 0, 0, 0, -2, 1 };
        assertTrue(ForcefieldSurface.eyeInside(modelView));
        modelView[14] = -4;
        assertFalse(ForcefieldSurface.eyeInside(modelView));
    }

    @Test
    public void sphereIsUnitRadiusAndOutwardWoundForInsideOutsidePasses() {
        float[] mesh = ForcefieldSurface.createSphere();
        assertEquals(32 * 64 * 12, mesh.length);
        for (int i = 0; i < mesh.length; i += 3) {
            assertEquals(1, mesh[i] * mesh[i] + mesh[i + 1] * mesh[i + 1] + mesh[i + 2] * mesh[i + 2], 0.000001);
        }
        for (int i = 0; i < mesh.length; i += 12) {
            // Diagonals avoid the degenerate edge at each pole.
            double ax = mesh[i + 6] - mesh[i], ay = mesh[i + 7] - mesh[i + 1], az = mesh[i + 8] - mesh[i + 2];
            double bx = mesh[i + 9] - mesh[i + 3], by = mesh[i + 10] - mesh[i + 4], bz = mesh[i + 11] - mesh[i + 5];
            double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
            assertTrue("Outward winding", nx * mesh[i + 3] + ny * mesh[i + 4] + nz * mesh[i + 5] > 0);
        }
    }
}
