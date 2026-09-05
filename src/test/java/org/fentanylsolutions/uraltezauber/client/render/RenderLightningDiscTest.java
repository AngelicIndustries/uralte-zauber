package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.InputStream;
import java.security.MessageDigest;

import org.junit.Test;

public class RenderLightningDiscTest {

    private static final double EPSILON = 1.0E-7;
    private static final String ENTITY_TEXTURES = "/assets/uraltezauber/textures/entity/";

    @Test
    public void originalSpinRateAndHeightArePreservedIncludingPartialTicks() {
        assertEquals(0.01, RenderLightningDisc.Y_OFFSET, 0);
        assertEquals(0, RenderLightningDisc.rotationAngle(0, 0), 0);
        assertEquals(4, RenderLightningDisc.rotationAngle(0, 0.5F), 0);
        assertEquals(84, RenderLightningDisc.rotationAngle(10, 0.5F), 0);
        assertEquals(360, RenderLightningDisc.rotationAngle(45, 0), 0);
        assertEquals(RenderLightningDisc.rotationAngle(10, 1), RenderLightningDisc.rotationAngle(11, 0), 0);
    }

    @Test
    public void flatDiscKeepsTwoBlockDiameterAndOriginalTextureOrientation() {
        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (ForceOrbMesh.Vertex vertex : ForceOrbMesh.VERTICES) {
            double z = RenderLightningDisc.localZ(vertex);
            double x = vertex.x();
            assertEquals(x + 0.5, vertex.u(), EPSILON);
            assertEquals(z + 0.5, vertex.v(), EPSILON);
            minX = Math.min(minX, x * RenderLightningDisc.SCALE);
            maxX = Math.max(maxX, x * RenderLightningDisc.SCALE);
            minZ = Math.min(minZ, z * RenderLightningDisc.SCALE);
            maxZ = Math.max(maxZ, z * RenderLightningDisc.SCALE);
        }
        assertEquals(-1, minX, EPSILON);
        assertEquals(1, maxX, EPSILON);
        assertEquals(-1, minZ, EPSILON);
        assertEquals(1, maxZ, EPSILON);
    }

    @Test
    public void onlyOuterFringeFadesWhileInnerSigilRetainsOriginalAlpha() {
        for (ForceOrbMesh.Vertex vertex : ForceOrbMesh.VERTICES) {
            double radius = Math.hypot(vertex.x(), RenderLightningDisc.localZ(vertex));
            if (radius <= 14.0 / 32 + EPSILON) {
                assertEquals(1, vertex.alpha(), EPSILON);
            }
            if (radius >= 0.5 - EPSILON) {
                assertEquals(0, vertex.alpha(), EPSILON);
            }
            assertTrue(vertex.alpha() >= 0 && vertex.alpha() <= 1);
        }
    }

    @Test
    public void filteredDiscUsesAnExactCopyWithoutChangingSigilSampling() throws Exception {
        assertEquals("uraltezauber:textures/entity/lightning_disc.png", RenderLightningDisc.TEXTURE.toString());
        String originalHash = "984800b2adfaabc5ca62532d3fdd6439c7d956e9e5ec387050964f94ae6e0985";
        assertEquals(originalHash, checksum(ENTITY_TEXTURES + "lightning_disc.png"));
        assertEquals(originalHash, checksum(ENTITY_TEXTURES + "lightning_sigil.png"));
        try (InputStream metadata = getClass().getResourceAsStream(ENTITY_TEXTURES + "lightning_disc.png.mcmeta")) {
            assertNotNull(metadata);
        }
        try (InputStream metadata = getClass().getResourceAsStream(ENTITY_TEXTURES + "lightning_sigil.png.mcmeta")) {
            assertNull(metadata);
        }
    }

    private String checksum(String path) throws Exception {
        try (InputStream source = getClass().getResourceAsStream(path)) {
            assertNotNull(source);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[4096];
            for (int count; (count = source.read(buffer)) != -1;) {
                digest.update(buffer, 0, count);
            }
            StringBuilder hex = new StringBuilder();
            for (byte value : digest.digest()) {
                hex.append(String.format("%02x", value & 0xff));
            }
            return hex.toString();
        }
    }
}
