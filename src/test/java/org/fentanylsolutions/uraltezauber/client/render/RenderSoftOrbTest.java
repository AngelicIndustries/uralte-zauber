package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.security.MessageDigest;

import javax.imageio.ImageIO;

import org.fentanylsolutions.uraltezauber.common.entity.EntityDarknessOrb;
import org.fentanylsolutions.uraltezauber.common.entity.EntityForceOrb;
import org.fentanylsolutions.uraltezauber.common.entity.EntityHomingSpark;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicFireball;
import org.junit.Test;

public class RenderSoftOrbTest {

    @Test
    public void forceOrbKeepsAcceptedScaleTextureAndCachedMesh() {
        RenderSoftOrb.Appearance force = RenderSoftOrb.appearanceFor(EntityForceOrb.class);
        assertEquals(0.7F, force.scale, 0);
        assertEquals("uraltezauber:textures/entity/force_orb.png", force.texture.toString());
        assertSame(ForceOrbMesh.VERTICES, force.vertices);
    }

    @Test
    public void darknessOrbKeepsWholeTextureAndOriginalBillboardDimensions() {
        RenderSoftOrb.Appearance darkness = RenderSoftOrb.appearanceFor(EntityDarknessOrb.class);
        assertSame(darkness, RenderSoftOrb.appearanceFor(EntityDarknessOrb.class));
        assertEquals(0.6F, darkness.scale, 0);
        assertEquals("uraltezauber:textures/entity/darkness_orb.png", darkness.texture.toString());
        assertEquals(4, darkness.vertices.length);
        for (ForceOrbMesh.Vertex vertex : darkness.vertices) {
            assertEquals(1, vertex.alpha(), 0);
            assertEquals(0.5, Math.abs(vertex.x()), 0);
            assertEquals(0.5, Math.abs(vertex.y() - 0.25), 0);
            assertEquals(vertex.x() + 0.5, vertex.u(), 0);
            assertEquals(0.75 - vertex.y(), vertex.v(), 0);
        }
    }

    @Test
    public void unrelatedProjectilesDoNotEnterOrbRenderer() {
        assertNull(RenderSoftOrb.appearanceFor(EntityHomingSpark.class));
        assertNull(RenderSoftOrb.appearanceFor(EntityMagicFireball.class));
    }

    @Test
    public void originalDarknessArtworkIsUnmodifiedAndAlreadyHasTransparentBorders() throws Exception {
        String path = "/assets/uraltezauber/textures/entity/darkness_orb.png";
        try (InputStream source = getClass().getResourceAsStream(path)) {
            assertNotNull(source);
            MessageDigest checksum = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[4096];
            for (int count; (count = source.read(buffer)) != -1;) {
                checksum.update(buffer, 0, count);
            }
            StringBuilder hex = new StringBuilder();
            for (byte value : checksum.digest()) {
                hex.append(String.format("%02x", value & 0xff));
            }
            assertEquals("dc45b09b5b36429b47b769b28779697d7fe8b5ceebf24010b336dac7dfa73075", hex.toString());
        }
        try (InputStream source = getClass().getResourceAsStream(path)) {
            BufferedImage texture = ImageIO.read(source);
            for (int x = 0; x < texture.getWidth(); x++) {
                assertEquals(0, texture.getRGB(x, 0) >>> 24);
                assertEquals(0, texture.getRGB(x, texture.getHeight() - 1) >>> 24);
            }
            for (int y = 0; y < texture.getHeight(); y++) {
                assertEquals(0, texture.getRGB(0, y) >>> 24);
                assertEquals(0, texture.getRGB(texture.getWidth() - 1, y) >>> 24);
            }
        }
    }
}
