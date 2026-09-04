package org.fentanylsolutions.uraltezauber.client.render;

/** Cached original crossed-bolt faces, split along their intersection for translucent drawing. */
final class LightningArrowMesh {

    static final float MODEL_SCALE = 0.05625F;
    static final double HALF_LENGTH = 8;
    static final double HALF_WIDTH = 2;
    private static final double[] SIDE_COS = { 0, -1, 0, 1 };
    private static final double[] SIDE_SIN = { 1, 0, -1, 0 };

    final Face[] faces = new Face[8];

    LightningArrowMesh() {
        for (int side = 0; side < 4; side++) {
            faces[side * 2] = new Face(side, -HALF_WIDTH, 0);
            faces[side * 2 + 1] = new Face(side, 0, HALF_WIDTH);
        }
    }

    void sortForView(float arrowYaw, float arrowPitch, float cameraYaw, float cameraPitch) {
        double yaw = Math.toRadians(cameraYaw);
        double pitch = Math.toRadians(cameraPitch);
        double forwardX = -Math.sin(yaw) * Math.cos(pitch);
        double forwardY = -Math.sin(pitch);
        double forwardZ = Math.cos(yaw) * Math.cos(pitch);

        // Invert Y(yaw-90), Z(pitch), X(45). Lightning Arrow does NOT use Force Arrow's extra Y(180).
        double arrowY = Math.toRadians(arrowYaw - 90);
        double x1 = Math.cos(arrowY) * forwardX - Math.sin(arrowY) * forwardZ;
        double z1 = Math.sin(arrowY) * forwardX + Math.cos(arrowY) * forwardZ;
        double arrowP = Math.toRadians(arrowPitch);
        double y2 = -Math.sin(arrowP) * x1 + Math.cos(arrowP) * forwardY;
        double diagonal = Math.sqrt(0.5);
        sort(diagonal * (y2 + z1), diagonal * (-y2 + z1));
    }

    void sort(double viewY, double viewZ) {
        // All face centres share x=0 and the same longitudinal extent.
        for (Face face : faces) {
            face.depth = face.centreY * viewY + face.centreZ * viewZ;
        }
        // Eight faces: insertion sort avoids a scratch array or per-frame geometry allocation.
        for (int index = 1; index < faces.length; index++) {
            Face face = faces[index];
            int before = index - 1;
            while (before >= 0 && faces[before].depth < face.depth) {
                faces[before + 1] = faces[before--];
            }
            faces[before + 1] = face;
        }
    }

    static final class Face {

        final double[] xyz;
        final double[] u;
        final double[] v;
        final double centreY;
        final double centreZ;
        double depth;

        private Face(int side, double minWidth, double maxWidth) {
            double lowY = minWidth * SIDE_COS[side];
            double lowZ = minWidth * SIDE_SIN[side];
            double highY = maxWidth * SIDE_COS[side];
            double highZ = maxWidth * SIDE_SIN[side];
            xyz = new double[] { -HALF_LENGTH, lowY, lowZ, HALF_LENGTH, lowY, lowZ, HALF_LENGTH, highY, highZ,
                -HALF_LENGTH, highY, highZ };
            centreY = (lowY + highY) / 2;
            centreZ = (lowZ + highZ) / 2;
            // Sample only the original 16x5 bolt region of the 32px atlas. The half-texel inset
            // prevents linear filtering from picking up the unused artwork below/right of the bolt.
            double minV = (0.5 + (minWidth + HALF_WIDTH) / (2 * HALF_WIDTH) * 4) / 32;
            double maxV = (0.5 + (maxWidth + HALF_WIDTH) / (2 * HALF_WIDTH) * 4) / 32;
            u = new double[] { 0.5 / 32, 15.5 / 32, 15.5 / 32, 0.5 / 32 };
            v = new double[] { minV, minV, maxV, maxV };
        }
    }
}
