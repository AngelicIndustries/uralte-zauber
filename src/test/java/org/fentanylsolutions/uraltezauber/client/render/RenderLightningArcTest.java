package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import net.minecraft.util.Vec3;

import org.junit.Test;

public class RenderLightningArcTest {

    private static final double EPSILON = 1.0E-9;

    @Test
    public void targetedArcUsesOriginalThinWidthAndExactEndpoint() {
        RenderLightningArc.ArcGeometry geometry = RenderLightningArc.createGeometry(new Random(14), 6, false);

        assertEquals(0.04, RenderLightningArc.BASE_HALF_WIDTH, EPSILON);
        assertPoint(geometry.points.get(0), 0, 0, 0);
        assertPoint(geometry.points.get(geometry.points.size() - 1), 0, 0, 6);
    }

    @Test
    public void mainPathOnlyJittersAcrossTheBoltAxis() {
        double length = 6;
        RenderLightningArc.ArcGeometry geometry = RenderLightningArc.createGeometry(new Random(23), length, false);
        double segmentLength = length / (geometry.points.size() - 1);

        for (int index = 1; index < geometry.points.size() - 1; index++) {
            Vec3 point = geometry.points.get(index);
            assertEquals(segmentLength * index, point.zCoord, EPSILON);
            assertTrue(Math.abs(point.xCoord) <= 0.15);
            assertTrue(Math.abs(point.yCoord) <= 0.15);
        }
    }

    @Test
    public void freeArcJittersItsEndpoint() {
        RenderLightningArc.ArcGeometry geometry = RenderLightningArc.createGeometry(new Random(37), 3, true);
        Vec3 endpoint = geometry.points.get(geometry.points.size() - 1);

        assertEquals(3, endpoint.zCoord, EPSILON);
        assertTrue(Math.abs(endpoint.xCoord) > EPSILON || Math.abs(endpoint.yCoord) > EPSILON);
        assertTrue(Math.abs(endpoint.xCoord) <= 0.15);
        assertTrue(Math.abs(endpoint.yCoord) <= 0.15);
    }

    @Test
    public void wandTipArcCompensatesNearCameraJitterWithoutMovingItsEndpoints() {
        RenderLightningArc.ArcGeometry original = RenderLightningArc.createGeometry(new Random(23), 6, false);
        RenderLightningArc.ArcGeometry wandTip = RenderLightningArc.createGeometry(new Random(23), 6, false, true);
        Vec3 originalFirstKink = original.points.get(1);
        Vec3 wandTipFirstKink = wandTip.points.get(1);

        assertPoint(wandTip.points.get(0), 0, 0, 0);
        assertPoint(wandTip.points.get(wandTip.points.size() - 1), 0, 0, 6);
        assertEquals(originalFirstKink.zCoord, wandTipFirstKink.zCoord, EPSILON);
        assertEquals(originalFirstKink.xCoord * 2 / 3, wandTipFirstKink.xCoord, EPSILON);
        assertEquals(originalFirstKink.yCoord * 2 / 3, wandTipFirstKink.yCoord, EPSILON);
    }

    @Test
    public void originalMultiSegmentAndNestedForksAreRepresented() {
        boolean foundMultiSegmentFork = false;
        boolean foundNestedFork = false;
        for (int seed = 0; seed < 200 && !(foundMultiSegmentFork && foundNestedFork); seed++) {
            RenderLightningArc.ArcGeometry geometry = RenderLightningArc.createGeometry(new Random(seed), 10, false);
            for (RenderLightningArc.Branch branch : geometry.branches) {
                if (branch.widthScale == 0.8 && branch.points.length > 2) {
                    foundMultiSegmentFork = true;
                }
                if (branch.widthScale == 0.6) {
                    foundNestedFork = true;
                    assertEquals(2, branch.points.length);
                }
            }
        }

        assertTrue(foundMultiSegmentFork);
        assertTrue(foundNestedFork);
    }

    @Test
    public void readyEffectRenderingIsOnlySelectedForComplementary() {
        assertFalse(RenderLightningArc.usesReadyEffectStyle(null));
        assertFalse(RenderLightningArc.usesReadyEffectStyle("BSL_v10.1.3.zip"));
        assertTrue(RenderLightningArc.usesReadyEffectStyle("ComplementaryReimagined_r5.8.1.zip"));
    }

    private static void assertPoint(Vec3 point, double x, double y, double z) {
        assertEquals(x, point.xCoord, EPSILON);
        assertEquals(y, point.yCoord, EPSILON);
        assertEquals(z, point.zCoord, EPSILON);
    }
}
