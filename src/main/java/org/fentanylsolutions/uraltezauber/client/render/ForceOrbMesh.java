package org.fentanylsolutions.uraltezauber.client.render;

import com.github.bsideup.jabel.Desugar;

/** Cached billboard geometry; only the outer two texels of the original 32px sprite are feathered. */
final class ForceOrbMesh {

    private static final int SEGMENTS = 64;
    private static final double FADE_START = 14.0 / 32;
    private static final double RADIUS = 0.5;
    static final Vertex[] VERTICES = createVertices();

    private ForceOrbMesh() {}

    static float edgeOpacity(double radius) {
        double t = Math.max(0, Math.min(1, (radius - FADE_START) / (RADIUS - FADE_START)));
        return (float) (1 - t * t * (3 - 2 * t));
    }

    private static Vertex[] createVertices() {
        // Keep the core/ring completely unchanged; subdivide the fringe to interpolate its smooth falloff.
        double[] radii = { 0, FADE_START, 14.5 / 32, 15.0 / 32, 15.5 / 32, RADIUS };
        Vertex[] vertices = new Vertex[(radii.length - 1) * SEGMENTS * 4];
        int index = 0;
        for (int band = 0; band < radii.length - 1; band++) {
            for (int segment = 0; segment < SEGMENTS; segment++) {
                double angle = segment * Math.PI * 2 / SEGMENTS;
                double nextAngle = (segment + 1) * Math.PI * 2 / SEGMENTS;
                vertices[index++] = vertex(radii[band], angle);
                vertices[index++] = vertex(radii[band + 1], angle);
                vertices[index++] = vertex(radii[band + 1], nextAngle);
                vertices[index++] = vertex(radii[band], nextAngle);
            }
        }
        return vertices;
    }

    private static Vertex vertex(double radius, double angle) {
        double x = radius * Math.cos(angle);
        double y = radius * Math.sin(angle);
        return new Vertex(x, y + 0.25, x + 0.5, 0.5 - y, edgeOpacity(radius));
    }

    @Desugar
    record Vertex(double x, double y, double u, double v, float alpha) {}
}
