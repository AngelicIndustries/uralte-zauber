package org.fentanylsolutions.uraltezauber.client.particle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.fentanylsolutions.uraltezauber.client.render.SoftProjectileRenderPass;
import org.junit.Test;

public class EntitySmokeCloudFXTest {

    @Test
    public void smokeUsesSharedSoftPassWithoutAnOpaqueDepthPolicy() throws Exception {
        assertTrue(SoftProjectileRenderPass.Renderer.class.isAssignableFrom(EntitySmokeCloudFX.class));
        assertEquals(
            SoftProjectileRenderPass.Renderer.class,
            EntitySmokeCloudFX.class.getMethod("writesDepth")
                .getDeclaringClass());
    }

    @Test
    public void parallelBillboardsSortByViewDepthRatherThanRadialDistance() {
        EntitySmokeCloudFX.Cloud nearOffAxis = cloud(100, 0, 2);
        EntitySmokeCloudFX.Cloud farOnAxis = cloud(0, 0, 5);
        EntitySmokeCloudFX.Cloud[] clouds = { nearOffAxis, farOnAxis };
        EntitySmokeCloudFX.sortClouds(clouds, 0, 0, 0, 0, 0, 1);
        assertSame(farOnAxis, clouds[0]);
        assertSame(nearOffAxis, clouds[1]);

        EntitySmokeCloudFX.sortClouds(clouds, 0, 0, 10, 0, 0, -1);
        assertSame(nearOffAxis, clouds[0]);
        assertSame(farOnAxis, clouds[1]);
    }

    @Test
    public void cameraPitchAndLargeCoordinatesAreRespectedWithoutReplacingClouds() {
        EntitySmokeCloudFX.Cloud low = cloud(30000000, -5, 0);
        EntitySmokeCloudFX.Cloud high = cloud(30000000, 4, 0);
        EntitySmokeCloudFX.Cloud[] clouds = { low, high };
        EntitySmokeCloudFX.sortClouds(clouds, 30000000, 0, 0, 0, 1, 0);
        assertSame(high, clouds[0]);
        assertSame(low, clouds[1]);
        EntitySmokeCloudFX.sortClouds(clouds, 30000000, 0, 0, 0, -1, 0);
        assertSame(low, clouds[0]);

        EntitySmokeCloudFX.Cloud near = cloud(30000000.125, 0, 0);
        EntitySmokeCloudFX.Cloud far = cloud(30000000.25, 0, 0);
        EntitySmokeCloudFX.Cloud[] distantClouds = { near, far };
        EntitySmokeCloudFX.sortClouds(distantClouds, 30000000, 0, 0, 1, 0, 0);
        assertSame(far, distantClouds[0]);
        assertSame(near, distantClouds[1]);
    }

    @Test
    public void equalDepthOrderIsStableAcrossFrames() {
        EntitySmokeCloudFX.Cloud first = cloud(1, 0, 3);
        EntitySmokeCloudFX.Cloud second = cloud(-1, 0, 3);
        EntitySmokeCloudFX.Cloud[] clouds = { first, second };
        for (int frame = 0; frame < 100; frame++) {
            EntitySmokeCloudFX.sortClouds(clouds, frame * 0.01, 0, 0, 0, 0, 1);
            assertSame(first, clouds[0]);
            assertSame(second, clouds[1]);
        }
    }

    @Test
    public void originalThirtyPercentFadeWindowsArePreservedAndInterpolateSmoothly() {
        EntitySmokeCloudFX.Cloud cloud = cloud(0, 0, 0);
        assertEquals(0, cloud.getAlpha(0), 0);
        assertEquals(0.5F, cloud.getAlpha(12), 1.0E-6F);
        assertEquals(1, cloud.getAlpha(24), 1.0E-6F);
        assertEquals(1, cloud.getAlpha(40), 0);
        assertEquals(1, cloud.getAlpha(56), 1.0E-6F);
        assertEquals(0.5F, cloud.getAlpha(68), 1.0E-6F);
        assertEquals(0, cloud.getAlpha(80), 0);
        assertEquals(0, cloud.getAlpha(90), 0);
        assertEquals(0.5F / 24, cloud.getAlpha(0.5F), 1.0E-6F);
        assertEquals(0.5F / 24, cloud.getAlpha(79.5F), 1.0E-6F);
    }

    @Test
    public void initialSmokeFlashRemainsBlackAndNonAdditiveWhenDeferred() {
        EntityMagicFlashFX flash = EntityMagicFlashFX.unlit(null, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        assertTrue(flash.usesUnlitRendering());
        assertFalse(flash.writesDepth());
        assertEquals(0, flash.getFXLayer());
        for (int tick = 0; tick < 6; tick++) {
            assertEquals(0, flash.getRedColorF(), 0);
            assertEquals(0, flash.getGreenColorF(), 0);
            assertEquals(0, flash.getBlueColorF(), 0);
            flash.onUpdate();
        }
    }

    private static EntitySmokeCloudFX.Cloud cloud(double x, double y, double z) {
        return new EntitySmokeCloudFX.Cloud(x, y, z, null, 0.15F, 1, 80);
    }
}
