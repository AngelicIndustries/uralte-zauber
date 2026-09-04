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

public class ForceArrowMeshTest {

    private static final double EPSILON = 1.0E-8;

    @Test
    public void ringMotionKeepsOriginalCycleAndInterpolatesBetweenTicks() {
        for (int tick = 0; tick < 20; tick++) {
            for (int ring = 0; ring < 5; ring++) {
                double age = ring + (tick % 3) / 3D;
                assertEquals(age, ForceArrowMesh.ringAge(ring, tick, 0), EPSILON);
                assertEquals(-10 + age * 4, ForceArrowMesh.ringX(age), EPSILON);
                assertEquals(2 + (Math.sqrt(age * 2) - 0.6) * 2, ForceArrowMesh.ringWidth(age), EPSILON);
                assertEquals(age + 1 / 6D, ForceArrowMesh.ringAge(ring, tick, 0.5F), EPSILON);
            }
        }
        assertEquals(ForceArrowMesh.ringAge(1, 3, 0), ForceArrowMesh.ringAge(0, 2, 1), EPSILON);
    }

    @Test
    public void allFiveRingsRetainSizeOpacityAndOppositeFaceWindings() {
        ForceArrowMesh mesh = new ForceArrowMesh();
        mesh.update(1, 0.5F);
        for (int ring = 0; ring < 5; ring++) {
            double age = ForceArrowMesh.ringAge(ring, 1, 0.5F);
            double x = ForceArrowMesh.ringX(age);
            double width = ForceArrowMesh.ringWidth(age);
            int front = 0;
            int back = 0;
            double area = 0;
            for (int index = 0; index < mesh.count; index++) {
                ForceArrowMesh.Quad quad = mesh.quads[index];
                if (quad.u[0] < 0.5 || Math.abs(quad.xyz[0] - x) > EPSILON) {
                    continue;
                }
                assertEquals(1 - ring * 0.2F, quad.alpha, EPSILON);
                double winding = axialWinding(quad);
                if (winding > 0) {
                    front++;
                } else {
                    back++;
                }
                area += Math.abs(winding);
                for (int vertex = 0; vertex < 4; vertex++) {
                    assertEquals(x, quad.xyz[vertex * 3], EPSILON);
                    assertTrue(Math.abs(quad.xyz[vertex * 3 + 1]) <= width + EPSILON);
                    assertTrue(Math.abs(quad.xyz[vertex * 3 + 2]) <= width + EPSILON);
                }
            }
            assertEquals(4, front);
            assertEquals(4, back);
            assertEquals(2 * 4 * width * width, area, EPSILON);
        }
    }

    @Test
    public void partitioningPreservesBodyAreaAndDoesNotSpanAnyAxialIntersection() {
        ForceArrowMesh mesh = new ForceArrowMesh();
        mesh.update(1, 0.5F);
        double area = 0;
        for (int index = 0; index < mesh.count; index++) {
            ForceArrowMesh.Quad quad = mesh.quads[index];
            if (quad.u[0] > 0.5 || quad.v[0] > 0.5) {
                continue;
            }
            double minX = quad.xyz[0];
            double maxX = quad.xyz[3];
            assertTrue(minX >= -10 && maxX <= 10);
            double width = Math.hypot(quad.xyz[7] - quad.xyz[4], quad.xyz[8] - quad.xyz[5]);
            area += (maxX - minX) * width;
            for (int plane = -1; plane < 5; plane++) {
                double cut = plane < 0 ? -5 : ForceArrowMesh.ringX(ForceArrowMesh.ringAge(plane, 1, 0.5F));
                assertTrue(cut <= minX + EPSILON || cut >= maxX - EPSILON);
            }
        }
        assertEquals(4 * 20 * 8, area, EPSILON);
        assertEquals(0.05625F * 0.8F, ForceArrowMesh.MODEL_SCALE, 0);
    }

    @Test
    public void smoothSamplingStaysInsideEachOriginalAtlasRegion() {
        ForceArrowMesh mesh = new ForceArrowMesh();
        mesh.update(2, 0.9F);
        for (int index = 0; index < mesh.count; index++) {
            ForceArrowMesh.Quad quad = mesh.quads[index];
            boolean ring = quad.u[0] > 0.5;
            boolean cap = quad.v[0] > 0.5;
            double minU = (ring ? 16.5 : 0.5) / 32;
            double maxU = (ring ? 31.5 : cap ? 6.5 : 13.5) / 32;
            double minV = (cap ? 25.5 : 0.5) / 32;
            double maxV = (cap ? 31.5 : ring ? 15.5 : 6.5) / 32;
            for (int vertex = 0; vertex < 4; vertex++) {
                assertTrue(quad.u[vertex] >= minU - EPSILON && quad.u[vertex] <= maxU + EPSILON);
                assertTrue(quad.v[vertex] >= minV - EPSILON && quad.v[vertex] <= maxV + EPSILON);
            }
        }
    }

    @Test
    public void sortingReversesWithCameraAndReusesAllGeometryBuffersAcrossAnimation() {
        ForceArrowMesh mesh = new ForceArrowMesh();
        Set<ForceArrowMesh.Quad> original = Collections.newSetFromMap(new IdentityHashMap<>());
        Collections.addAll(original, mesh.quads);
        for (int frame = 0; frame < 120; frame++) {
            mesh.update(frame / 6, (frame % 6) / 6F);
            assertTrue(mesh.count <= mesh.quads.length);
            mesh.sortForView(0, 0, 0, 0);
            assertSorted(mesh);
            assertEquals(-centreX(mesh.quads[0]), mesh.quads[0].depth, EPSILON);
            assertTrue(centreX(mesh.quads[0]) < centreX(mesh.quads[mesh.count - 1]));
            mesh.sortForView(0, 0, 180, 0);
            assertSorted(mesh);
            assertEquals(centreX(mesh.quads[0]), mesh.quads[0].depth, EPSILON);
            assertTrue(centreX(mesh.quads[0]) > centreX(mesh.quads[mesh.count - 1]));
            for (ForceArrowMesh.Quad quad : mesh.quads) {
                assertTrue(original.contains(quad));
            }
        }
    }

    @Test
    public void forceArrowAtlasRemainsByteForByteOriginal() throws Exception {
        try (InputStream source = getClass()
            .getResourceAsStream("/assets/uraltezauber/textures/entity/force_arrow.png")) {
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
            assertEquals("232fa2e07ac4c0ea3a083ba983265cd97fb4b66d72192b496401a4803be6aabf", hex.toString());
        }
    }

    private static double axialWinding(ForceArrowMesh.Quad quad) {
        return (quad.xyz[4] - quad.xyz[1]) * (quad.xyz[8] - quad.xyz[2])
            - (quad.xyz[5] - quad.xyz[2]) * (quad.xyz[7] - quad.xyz[1]);
    }

    private static double centreX(ForceArrowMesh.Quad quad) {
        return (quad.xyz[0] + quad.xyz[3] + quad.xyz[6] + quad.xyz[9]) / 4;
    }

    private static void assertSorted(ForceArrowMesh mesh) {
        for (int index = 1; index < mesh.count; index++) {
            assertTrue(mesh.quads[index - 1].depth >= mesh.quads[index].depth);
        }
    }
}
