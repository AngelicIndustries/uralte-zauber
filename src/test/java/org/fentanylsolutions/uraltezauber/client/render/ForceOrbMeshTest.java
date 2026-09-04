package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.InputStream;
import java.security.MessageDigest;

import org.junit.Test;

public class ForceOrbMeshTest {

    private static final double EPSILON = 1.0E-7;

    @Test
    public void coreAndDetailedRingAreNotBlurredByEdgeMask() {
        for (double radius = 0; radius <= 14.0 / 32; radius += 1.0 / 128) {
            assertEquals(1, ForceOrbMesh.edgeOpacity(radius), EPSILON);
        }
    }

    @Test
    public void fringeFadesMonotonicallyToFullyTransparentBoundary() {
        float previous = 1;
        for (double radius = 14.0 / 32; radius <= 0.5; radius += 1.0 / 1024) {
            float alpha = ForceOrbMesh.edgeOpacity(radius);
            assertTrue(alpha >= 0 && alpha <= previous);
            previous = alpha;
        }
        assertEquals(0, previous, EPSILON);
        assertEquals(0, ForceOrbMesh.edgeOpacity(0.6), EPSILON);
        assertEquals(0.5, ForceOrbMesh.edgeOpacity(15.0 / 32), EPSILON);
    }

    @Test
    public void billboardPreservesOriginalSizeCentreAndUvMapping() {
        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (ForceOrbMesh.Vertex vertex : ForceOrbMesh.VERTICES) {
            minX = Math.min(minX, vertex.x());
            maxX = Math.max(maxX, vertex.x());
            minY = Math.min(minY, vertex.y());
            maxY = Math.max(maxY, vertex.y());
            assertEquals(vertex.x() + 0.5, vertex.u(), EPSILON);
            assertEquals(0.75 - vertex.y(), vertex.v(), EPSILON);
            assertTrue(vertex.u() >= 0 && vertex.u() <= 1);
            assertTrue(vertex.v() >= 0 && vertex.v() <= 1);
            double radius = Math.hypot(vertex.x(), vertex.y() - 0.25);
            assertTrue(radius <= 0.5 + EPSILON);
            if (radius >= 0.5 - EPSILON) {
                assertEquals(0, vertex.alpha(), EPSILON);
            }
        }
        assertEquals(-0.5, minX, EPSILON);
        assertEquals(0.5, maxX, EPSILON);
        assertEquals(-0.25, minY, EPSILON);
        assertEquals(0.75, maxY, EPSILON);
    }

    @Test
    public void artworkRetainsOriginalRingInsteadOfAlphaBlurredDerivative() throws Exception {
        try (
            InputStream source = getClass().getResourceAsStream("/assets/uraltezauber/textures/entity/force_orb.png")) {
            assertNotNull(source);
            MessageDigest checksum = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[4096];
            for (int count; (count = source.read(buffer)) != -1;) {
                checksum.update(buffer, 0, count);
            }
            byte[] digest = checksum.digest();
            StringBuilder hex = new StringBuilder();
            for (byte value : digest) {
                hex.append(String.format("%02x", value & 0xff));
            }
            assertEquals("e4ac862191f907ccfc66ace83848811bb25b052040fc95daffe2fb85366c1728", hex.toString());
        }
    }
}
