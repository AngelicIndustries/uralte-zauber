package industries.angelic.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;

import org.junit.After;
import org.junit.Test;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector4f;

import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public class WandCastingDiagnosticsTest {

    private static final double EPSILON = 1.0E-6;

    @After
    public void resetLightningTip() {
        LightningWandTipTuning.reset();
    }

    @Test
    public void onlyItemsWithRenderEffectsNeedMatrices() {
        assertFalse(WandCastingDiagnostics.needsItemMatrices(null, null));
        assertFalse(WandCastingDiagnostics.needsItemMatrices(null, new ItemStack(new Item())));
        assertTrue(WandCastingDiagnostics.needsItemMatrices(null, new ItemStack(ModItems.NOVICE_WAND)));
        assertTrue(WandCastingDiagnostics.needsItemMatrices(null, new ItemStack(ModItems.SPECTRAL_SWORD)));
    }

    @Test
    public void recursiveBackhandPassKeepsOuterFirstPersonFrame() {
        assertTrue(FirstPersonHandFrameCapture.shouldReplace(CastingHand.MAIN_HAND, 42, 0.5F, 42, 0.5F));
        assertFalse(FirstPersonHandFrameCapture.shouldReplace(CastingHand.OFF_HAND, 42, 0.5F, 42, 0.5F));
        assertTrue(FirstPersonHandFrameCapture.shouldReplace(CastingHand.OFF_HAND, 43, 0.5F, 42, 0.5F));
        assertTrue(FirstPersonHandFrameCapture.shouldReplace(CastingHand.OFF_HAND, 42, 0.75F, 42, 0.5F));
    }

    @Test
    public void exactTipCaptureIncludesBothPlayerOriginLightningSpells() {
        assertTrue(LightningWandTipPolicy.usesExactTip(SpellIds.LIGHTNING_RAY));
        assertTrue(LightningWandTipPolicy.usesExactTip(SpellIds.CHAIN_LIGHTNING));
        assertTrue(LightningWandTipPolicy.usesExactTip(SpellIds.LIGHTNING_WEB));
        assertTrue(LightningWandTipPolicy.usesExactTip(SpellIds.GRAPPLE));
        assertTrue(LightningWandTipPolicy.usesExactTip(SpellIds.LIFE_DRAIN));
        assertFalse(LightningWandTipPolicy.usesExactTip(SpellIds.ARC));
    }

    @Test
    public void iconAnchorStartsAtTheLastKnownCalibration() {
        assertEquals(LightningWandTipTuning.DEFAULT_X, LightningWandTipPolicy.iconTipX(), 0);
        assertEquals(LightningWandTipTuning.DEFAULT_Y, LightningWandTipPolicy.iconTipY(), 0);
        assertEquals(LightningWandTipTuning.DEFAULT_Z, LightningWandTipPolicy.iconTipZ(), 0);
    }

    @Test
    public void liveCalibrationImmediatelyFeedsTheSharedTipPolicy() {
        LightningWandTipTuning.set(0.2, 0.8, -0.05);

        assertEquals(0.2F, LightningWandTipPolicy.iconTipX(), 0);
        assertEquals(0.8F, LightningWandTipPolicy.iconTipY(), 0);
        assertEquals(-0.05F, LightningWandTipPolicy.iconTipZ(), 0);
    }

    @Test
    public void cadArrowMovementIsSolvedInScreenSpace() {
        Vec3 adjustment = LightningWandTipCad
            .solveScreenAdjustment(point(100, 100), point(101.5625, 100), point(100, 98.4375), 8, -4);

        assertNotNull(adjustment);
        assertEquals(0.08, adjustment.xCoord, EPSILON);
        assertEquals(0.04, adjustment.yCoord, EPSILON);
    }

    @Test
    public void cadFallsBackWhenTheRenderedAxesAreDegenerate() {
        Vec3 origin = point(100, 100);

        assertNull(LightningWandTipCad.solveScreenAdjustment(origin, point(101, 100), point(102, 100), 8, 0));
    }

    @Test
    public void firstPersonTipReprojectionPreservesScreenPositionAcrossDifferentFovs() {
        Matrix4f handProjection = perspective(70, 16F / 9F, 0.05F, 512);
        Matrix4f worldProjection = perspective(105, 16F / 9F, 0.05F, 512);
        Matrix4f inverseWorldProjection = Matrix4f.invert(worldProjection, null);
        Vector4f handEyePosition = new Vector4f(0.28F, -0.12F, -0.6F, 1);

        Vector4f worldEyePosition = WandCastingDiagnostics
            .reprojectEyePosition(handEyePosition, handProjection, inverseWorldProjection);

        assertNotNull(worldEyePosition);
        assertNormalizedPositionEquals(
            project(handProjection, handEyePosition),
            project(worldProjection, worldEyePosition));
        assertTrue(Math.abs(worldEyePosition.x) > Math.abs(handEyePosition.x));
        assertTrue(Math.abs(worldEyePosition.y) > Math.abs(handEyePosition.y));
    }

    @Test
    public void firstPersonTipReprojectionRejectsPointsOnTheProjectionPlane() {
        Matrix4f projection = perspective(70, 16F / 9F, 0.05F, 512);

        assertNull(
            WandCastingDiagnostics
                .reprojectEyePosition(new Vector4f(0, 0, 0, 1), projection, Matrix4f.invert(projection, null)));
    }

    @Test
    public void firstPersonLightningTipKeepsItsScreenPositionAtStableWorldDepth() {
        Matrix4f handProjection = perspective(70, 16F / 9F, 0.05F, 512);
        Matrix4f worldProjection = perspective(105, 16F / 9F, 0.05F, 512);
        Vector4f handEyePosition = new Vector4f(0.28F, -0.12F, -0.11F, 1);

        Vector4f worldEyePosition = WandCastingDiagnostics
            .reprojectEyePositionAtDepth(handEyePosition, handProjection, Matrix4f.invert(worldProjection, null), 0.7);

        assertNotNull(worldEyePosition);
        Vector4f handScreen = project(handProjection, handEyePosition);
        Vector4f worldScreen = project(worldProjection, worldEyePosition);
        assertEquals(handScreen.x, worldScreen.x, EPSILON);
        assertEquals(handScreen.y, worldScreen.y, EPSILON);
        assertEquals(-0.7, worldEyePosition.z, EPSILON);
    }

    private static Vec3 point(double x, double y) {
        return Vec3.createVectorHelper(x, y, 0);
    }

    private static void assertPoint(Vec3 point, double x, double y, double z) {
        assertEquals(x, point.xCoord, EPSILON);
        assertEquals(y, point.yCoord, EPSILON);
        assertEquals(z, point.zCoord, EPSILON);
    }

    private static Matrix4f perspective(float verticalFovDegrees, float aspect, float near, float far) {
        float cotangent = (float) (1 / Math.tan(Math.toRadians(verticalFovDegrees) / 2));
        Matrix4f projection = new Matrix4f();
        projection.setZero();
        projection.m00 = cotangent / aspect;
        projection.m11 = cotangent;
        projection.m22 = (far + near) / (near - far);
        projection.m23 = -1;
        projection.m32 = 2 * far * near / (near - far);
        return projection;
    }

    private static Vector4f project(Matrix4f projection, Vector4f eyePosition) {
        Vector4f clipPosition = Matrix4f.transform(projection, eyePosition, null);
        clipPosition.scale(1 / clipPosition.w);
        return clipPosition;
    }

    private static void assertNormalizedPositionEquals(Vector4f expected, Vector4f actual) {
        assertEquals(expected.x, actual.x, EPSILON);
        assertEquals(expected.y, actual.y, EPSILON);
        assertEquals(expected.z, actual.z, EPSILON);
    }
}
