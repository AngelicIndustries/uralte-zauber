package org.fentanylsolutions.uraltezauber.client.render;

import java.util.Arrays;
import java.util.Comparator;

/** Original crossed arrow and five rings, partitioned at intersections for back-to-front alpha drawing. */
final class ForceArrowMesh {

    static final int RING_COUNT = 5;
    static final float MODEL_SCALE = 0.05625F * 0.8F;
    private static final double CAP_X = -5;
    private static final double[] SIDE_COS = { 0, -1, 0, 1 };
    private static final double[] SIDE_SIN = { 1, 0, -1, 0 };
    private static final Comparator<Quad> BACK_TO_FRONT = Comparator.comparingDouble((Quad quad) -> quad.depth)
        .reversed();

    // At most 7 body sections * 4 faces * 2 width halves, plus 6 axial planes * 2 faces * 4 quarters.
    final Quad[] quads = new Quad[104];
    int count;
    private final double[] cuts = new double[8];

    ForceArrowMesh() {
        for (int index = 0; index < quads.length; index++) {
            quads[index] = new Quad();
        }
    }

    void update(int ticks, float partialTicks) {
        count = 0;
        cuts[0] = -10;
        cuts[1] = 10;
        cuts[2] = CAP_X;
        for (int ring = 0; ring < RING_COUNT; ring++) {
            double age = ringAge(ring, ticks, partialTicks);
            double x = ringX(age);
            cuts[ring + 3] = x;
            addAxialPlane(x, ringWidth(age), 1 - ring * 0.2F, 16, 0, 32, 16);
        }
        addAxialPlane(CAP_X, 3.5, 1, 0, 25, 7, 32);

        // Split the body where it crosses each ring/cap and the other body plane. No silhouette/UV changes:
        // this only prevents a long near/far-spanning face from incorrectly covering translucent rings.
        Arrays.sort(cuts);
        for (int section = 0; section < cuts.length - 1; section++) {
            if (cuts[section + 1] <= cuts[section]) {
                continue;
            }
            for (int side = 0; side < 4; side++) {
                addBody(side, cuts[section], cuts[section + 1], -4, 0);
                addBody(side, cuts[section], cuts[section + 1], 0, 4);
            }
        }
    }

    static double ringAge(int ring, int ticks, float partialTicks) {
        return ring + ((ticks % 3) + (double) partialTicks) / 3;
    }

    static double ringX(double age) {
        return -10 + age * 4;
    }

    static double ringWidth(double age) {
        return 2 + (Math.sqrt(age * 2) - 0.6) * 2;
    }

    void sortForView(float arrowYaw, float arrowPitch, float cameraYaw, float cameraPitch) {
        double yaw = Math.toRadians(cameraYaw);
        double pitch = Math.toRadians(cameraPitch);
        double forwardX = -Math.sin(yaw) * Math.cos(pitch);
        double forwardY = -Math.sin(pitch);
        double forwardZ = Math.cos(yaw) * Math.cos(pitch);

        // Invert the renderer's Y(yaw-90), Z(pitch), Y(180), X(45) rotations on the camera forward vector.
        double arrowY = Math.toRadians(arrowYaw - 90);
        double x1 = Math.cos(arrowY) * forwardX - Math.sin(arrowY) * forwardZ;
        double z1 = Math.sin(arrowY) * forwardX + Math.cos(arrowY) * forwardZ;
        double arrowP = Math.toRadians(arrowPitch);
        double x2 = Math.cos(arrowP) * x1 + Math.sin(arrowP) * forwardY;
        double y2 = -Math.sin(arrowP) * x1 + Math.cos(arrowP) * forwardY;
        double diagonal = Math.sqrt(0.5);
        sort(-x2, diagonal * (y2 - z1), diagonal * (-y2 - z1));
    }

    void sort(double viewX, double viewY, double viewZ) {
        for (int index = 0; index < count; index++) {
            Quad quad = quads[index];
            quad.depth = 0;
            for (int vertex = 0; vertex < 4; vertex++) {
                int offset = vertex * 3;
                quad.depth += (quad.xyz[offset] * viewX + quad.xyz[offset + 1] * viewY + quad.xyz[offset + 2] * viewZ)
                    / 4;
            }
        }
        Arrays.sort(quads, 0, count, BACK_TO_FRONT);
    }

    private void addAxialPlane(double x, double halfWidth, float alpha, int minU, int minV, int maxU, int maxV) {
        for (int face = 0; face < 2; face++) {
            for (int row = 0; row < 2; row++) {
                for (int column = 0; column < 2; column++) {
                    double lowY = (row - 1) * halfWidth;
                    double highY = row * halfWidth;
                    double lowZ = (column - 1) * halfWidth;
                    double highZ = column * halfWidth;
                    double startY = face == 0 ? lowY : highY;
                    double endY = face == 0 ? highY : lowY;
                    double vStart = (halfWidth + (face == 0 ? startY : -startY)) / (2 * halfWidth);
                    double vEnd = (halfWidth + (face == 0 ? endY : -endY)) / (2 * halfWidth);
                    Quad quad = quads[count++];
                    quad.alpha = alpha;
                    quad.vertex(0, x, startY, lowZ);
                    quad.vertex(1, x, startY, highZ);
                    quad.vertex(2, x, endY, highZ);
                    quad.vertex(3, x, endY, lowZ);
                    quad.uv(
                        sample(minU, maxU, (lowZ + halfWidth) / (2 * halfWidth)),
                        sample(minV, maxV, vStart),
                        sample(minU, maxU, (highZ + halfWidth) / (2 * halfWidth)),
                        sample(minV, maxV, vEnd));
                }
            }
        }
    }

    private void addBody(int side, double minX, double maxX, double minWidth, double maxWidth) {
        Quad quad = quads[count++];
        quad.alpha = 1;
        quad.vertex(0, minX, minWidth * SIDE_COS[side], minWidth * SIDE_SIN[side]);
        quad.vertex(1, maxX, minWidth * SIDE_COS[side], minWidth * SIDE_SIN[side]);
        quad.vertex(2, maxX, maxWidth * SIDE_COS[side], maxWidth * SIDE_SIN[side]);
        quad.vertex(3, minX, maxWidth * SIDE_COS[side], maxWidth * SIDE_SIN[side]);
        quad.uv(
            sample(0, 14, (minX + 10) / 20),
            sample(0, 7, (minWidth + 4) / 8),
            sample(0, 14, (maxX + 10) / 20),
            sample(0, 7, (maxWidth + 4) / 8));
    }

    private static double sample(int min, int max, double fraction) {
        // Linear filtering must not pick up an adjacent body/ring/cap region in the original 32px atlas.
        return (min + 0.5 + fraction * (max - min - 1)) / 32;
    }

    static final class Quad {

        final double[] xyz = new double[12];
        final double[] u = new double[4];
        final double[] v = new double[4];
        float alpha;
        double depth;

        private void vertex(int index, double x, double y, double z) {
            xyz[index * 3] = x;
            xyz[index * 3 + 1] = y;
            xyz[index * 3 + 2] = z;
        }

        private void uv(double minU, double minV, double maxU, double maxV) {
            u[0] = u[3] = minU;
            u[1] = u[2] = maxU;
            v[0] = v[1] = minV;
            v[2] = v[3] = maxV;
        }
    }
}
