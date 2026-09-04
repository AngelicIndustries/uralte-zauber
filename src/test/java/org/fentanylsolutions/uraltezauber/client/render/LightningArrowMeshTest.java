package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import org.junit.Test;

public class LightningArrowMeshTest {

    private static final double EPSILON = 1.0E-8;

    @Test
    public void splitFacesKeepOriginalBodyDimensionsAndArea() {
        LightningArrowMesh mesh = new LightningArrowMesh();
        assertEquals(0.05625F, LightningArrowMesh.MODEL_SCALE, 0);
        assertEquals(8, mesh.faces.length);
        double area = 0;
        for (LightningArrowMesh.Face face : mesh.faces) {
            assertEquals(-8, face.xyz[0], 0);
            assertEquals(8, face.xyz[3], 0);
            double width = Math.hypot(face.xyz[7] - face.xyz[4], face.xyz[8] - face.xyz[5]);
            assertEquals(2, width, 0);
            area += 16 * width;
            for (int vertex = 0; vertex < 4; vertex++) {
                double y = face.xyz[vertex * 3 + 1];
                double z = face.xyz[vertex * 3 + 2];
                assertTrue(y == 0 || z == 0);
                assertTrue(Math.abs(y) <= 2 && Math.abs(z) <= 2);
            }
        }
        assertEquals(4 * 16 * 4, area, 0);
    }

    @Test
    public void eachPlaneHasExactlyOneFacePerSideAndHalfWidth() {
        LightningArrowMesh mesh = new LightningArrowMesh();
        int positiveY = 0;
        int negativeY = 0;
        int positiveZ = 0;
        int negativeZ = 0;
        for (LightningArrowMesh.Face face : mesh.faces) {
            double normalY = -16 * (face.xyz[8] - face.xyz[2]);
            double normalZ = 16 * (face.xyz[7] - face.xyz[1]);
            if (normalY > 0) positiveY++;
            if (normalY < 0) negativeY++;
            if (normalZ > 0) positiveZ++;
            if (normalZ < 0) negativeZ++;
        }
        assertEquals(2, positiveY);
        assertEquals(2, negativeY);
        assertEquals(2, positiveZ);
        assertEquals(2, negativeZ);
    }

    @Test
    public void smoothUvMappingKeepsEverySplitContinuousAndInsideTheBoltAtlasRegion() {
        LightningArrowMesh mesh = new LightningArrowMesh();
        for (LightningArrowMesh.Face face : mesh.faces) {
            for (int vertex = 0; vertex < 4; vertex++) {
                assertTrue(face.u[vertex] >= 0.5 / 32 && face.u[vertex] <= 15.5 / 32);
                assertTrue(face.v[vertex] >= 0.5 / 32 && face.v[vertex] <= 4.5 / 32);
                assertEquals((0.5 + (face.xyz[vertex * 3] + 8) / 16 * 15) / 32, face.u[vertex], EPSILON);
                if (face.xyz[vertex * 3 + 1] == 0 && face.xyz[vertex * 3 + 2] == 0) {
                    assertEquals(2.5 / 32, face.v[vertex], EPSILON);
                }
            }
        }
    }

    @Test
    public void faceOrderMatchesActualArrowRotationsFromDifferentCameraAnglesAndReusesBuffers() {
        LightningArrowMesh mesh = new LightningArrowMesh();
        Set<LightningArrowMesh.Face> original = Collections.newSetFromMap(new IdentityHashMap<>());
        Collections.addAll(original, mesh.faces);
        for (float arrowYaw : new float[] { -170, -90, 0, 40, 160 }) {
            for (float arrowPitch : new float[] { -70, 0, 55 }) {
                for (float cameraYaw : new float[] { -120, 0, 90, 175 }) {
                    for (float cameraPitch : new float[] { -45, 0, 60 }) {
                        mesh.sortForView(arrowYaw, arrowPitch, cameraYaw, cameraPitch);
                        double previousDepth = Double.POSITIVE_INFINITY;
                        for (LightningArrowMesh.Face face : mesh.faces) {
                            assertTrue(original.contains(face));
                            double depth = projectedDepth(face, arrowYaw, arrowPitch, cameraYaw, cameraPitch);
                            assertEquals(depth, face.depth, EPSILON);
                            assertTrue(previousDepth + EPSILON >= depth);
                            previousDepth = depth;
                        }
                    }
                }
            }
        }
    }

    @Test
    public void originalLightningArrowArtworkIsUnmodified() throws Exception {
        try (InputStream source = getClass()
            .getResourceAsStream("/assets/uraltezauber/textures/entity/lightning_arrow.png")) {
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
            assertEquals("6a5e5a3914121592c627bc6b7e1bfa39739a46eaa8123ef7d8f2031c7cdf6161", hex.toString());
        }
    }

    private static double projectedDepth(LightningArrowMesh.Face face, float arrowYaw, float arrowPitch,
        float cameraYaw, float cameraPitch) {
        // Transform a face centre into world space using the original model rotations, then project it.
        // This deliberately has no Force Arrow Y(180) rotation.
        double roll = Math.toRadians(45);
        double y1 = Math.cos(roll) * face.centreY - Math.sin(roll) * face.centreZ;
        double z1 = Math.sin(roll) * face.centreY + Math.cos(roll) * face.centreZ;
        double pitch = Math.toRadians(arrowPitch);
        double x2 = -Math.sin(pitch) * y1;
        double y2 = Math.cos(pitch) * y1;
        double yaw = Math.toRadians(arrowYaw - 90);
        double x3 = Math.cos(yaw) * x2 + Math.sin(yaw) * z1;
        double z3 = -Math.sin(yaw) * x2 + Math.cos(yaw) * z1;
        double viewYaw = Math.toRadians(cameraYaw);
        double viewPitch = Math.toRadians(cameraPitch);
        return -x3 * Math.sin(viewYaw) * Math.cos(viewPitch) - y2 * Math.sin(viewPitch)
            + z3 * Math.cos(viewYaw) * Math.cos(viewPitch);
    }
}
