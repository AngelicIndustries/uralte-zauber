package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.security.MessageDigest;

import javax.imageio.ImageIO;

import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.junit.Test;

public class RenderUnlitCutoutProjectileTest {

    @Test
    public void everyLegacyCutoutRendererSharesDeferredSubmissionAndOpaqueDepthPolicy() throws Exception {
        ResourceLocation texture = new ResourceLocation("uraltezauber", "textures/entity/firebolt.png");
        RenderUnlitCutoutProjectile[] renderers = { new RenderMagicProjectile(0.2F, texture),
            new RenderMagicProjectile(0.7F, texture), new RenderMagicProjectile(1.5F, texture),
            new RenderMagicMissile(), new RenderBomb(texture, 0.6F), new RenderMagicArrow(texture, 8, 2, 16, 5, true),
            new RenderMagicArrow(texture, 8, 2, 16, 5, false), new RenderMagicArrow(texture, 16, 3, 22, 5, false) };
        for (RenderUnlitCutoutProjectile renderer : renderers) {
            assertTrue(renderer.writesDepth());
            assertEquals(
                RenderUnlitCutoutProjectile.class,
                renderer.getClass()
                    .getMethod(
                        "doRender",
                        Entity.class,
                        double.class,
                        double.class,
                        double.class,
                        float.class,
                        float.class)
                    .getDeclaringClass());
        }
    }

    @Test
    public void acceptedSoftProjectilesAndAdditiveSparkStillNeverWriteDepth() {
        SoftProjectileRenderPass.Renderer[] renderers = { new RenderSoftOrb(), new RenderLightningDisc(),
            new RenderForceArrow(), new RenderLightningArrow(), new RenderHomingSpark() };
        for (SoftProjectileRenderPass.Renderer renderer : renderers) {
            assertFalse(renderer.writesDepth());
        }
    }

    @Test
    public void renderPositionKeepsPartialTicksAndLargeWorldCoordinatePrecision() {
        assertEquals(2, RenderUnlitCutoutProjectile.relativePosition(12, 16, 0, 10), 0);
        assertEquals(3, RenderUnlitCutoutProjectile.relativePosition(12, 16, 0.25F, 10), 0);
        assertEquals(6, RenderUnlitCutoutProjectile.relativePosition(12, 16, 1, 10), 0);
        assertEquals(-3, RenderUnlitCutoutProjectile.relativePosition(-12, -16, 0.25F, -10), 0);
        assertEquals(
            0.1875,
            RenderUnlitCutoutProjectile.relativePosition(30000000.125, 30000000.25, 0.5F, 30000000),
            0);
    }

    @Test
    public void originalCutoutAssetsHaveNoSoftAlphaOrNewTextureFiltering() throws Exception {
        String[] textures = { "entity/magic_fireball", "entity/firebolt", "entity/magic_missile", "entity/dart",
            "entity/ice_shard", "entity/ice_lance", "entity/ice_charge", "items/firebomb", "items/smoke_bomb",
            "items/poison_bomb", "items/spark_bomb" };
        for (String name : textures) {
            String path = "/assets/uraltezauber/textures/" + name + ".png";
            try (InputStream source = getClass().getResourceAsStream(path)) {
                assertNotNull(path, source);
                BufferedImage texture = ImageIO.read(source);
                int visible = 0;
                int transparent = 0;
                for (int y = 0; y < texture.getHeight(); y++) {
                    for (int x = 0; x < texture.getWidth(); x++) {
                        int alpha = texture.getRGB(x, y) >>> 24;
                        assertTrue(path + " needs soft rendering if its alpha changes", alpha == 0 || alpha == 255);
                        if (alpha == 0) transparent++;
                        else visible++;
                    }
                }
                assertTrue(visible > 0);
                assertTrue(transparent > 0);
            }
            try (InputStream metadata = getClass().getResourceAsStream(path + ".mcmeta")) {
                assertNull("Keep original nearest-neighbour sampling for " + name, metadata);
            }
        }
        assertEquals(0.1F, RenderUnlitCutoutProjectile.ALPHA_CUTOFF, 0);
    }

    @Test
    public void fireAndMissileArtworkIsByteIdentical() throws Exception {
        assertEquals("6656c9827018d87064c519d1b9b4716567f281f725156c9c7aeca3c2cd248207", checksum("magic_fireball"));
        assertEquals("00b13da1b67dea812845efbe3b7c688099554f933f94906206c39921709ab6ac", checksum("firebolt"));
        assertEquals("12e5923545f05ddff2c301c8c7b4ccc6edc7d22fbbde8c9ad39c8b8bd8b258cf", checksum("magic_missile"));
    }

    private String checksum(String name) throws Exception {
        try (InputStream source = getClass()
            .getResourceAsStream("/assets/uraltezauber/textures/entity/" + name + ".png")) {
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
