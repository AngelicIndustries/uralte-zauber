package industries.angelic.uraltezauber.client.render;

import java.nio.FloatBuffer;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** Fixed-cost, camera-facing shooting stars orbiting the unit time sphere. No particle entities or history buffers. */
final class SpeedTimeComets {

    static final int COMET_COUNT = 48;
    private static final int SEGMENTS = 12;
    private static final int HEAD_SEGMENTS = 12;
    private static final Orbit[] ORBITS = createOrbits();
    private static final FloatBuffer VIEW = BufferUtils.createFloatBuffer(16);
    // One reused strip; all trails are evaluated from the same pause-aware render time.
    private static final double[] POINTS = new double[(SEGMENTS + 1) * 3];
    private static final double[] SIDES = new double[(SEGMENTS + 1) * 3];

    static double trailScale(float rate) {
        return 1 + .25 * Math.max(0, Math.min(3, rate - 1));
    }

    static void draw(float time, float rate, float fade) {
        double stretch = trailScale(rate);
        VIEW.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, VIEW);
        double scale = Math.sqrt(VIEW.get(0) * VIEW.get(0) + VIEW.get(4) * VIEW.get(4) + VIEW.get(8) * VIEW.get(8));
        if (scale < 1.0E-6) return;
        double rx = VIEW.get(0) / scale, ry = VIEW.get(4) / scale, rz = VIEW.get(8) / scale;
        double ux = VIEW.get(1) / scale, uy = VIEW.get(5) / scale, uz = VIEW.get(9) / scale;
        // Camera position in the already translated/scaled sphere's local coordinates.
        double cx = -(VIEW.get(0) * VIEW.get(12) + VIEW.get(1) * VIEW.get(13) + VIEW.get(2) * VIEW.get(14))
            / (scale * scale);
        double cy = -(VIEW.get(4) * VIEW.get(12) + VIEW.get(5) * VIEW.get(13) + VIEW.get(6) * VIEW.get(14))
            / (scale * scale);
        double cz = -(VIEW.get(8) * VIEW.get(12) + VIEW.get(9) * VIEW.get(13) + VIEW.get(10) * VIEW.get(14))
            / (scale * scale);

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_CULL_FACE);
            // Keep scene depth testing and never change the framebuffer's alpha.
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
            Tessellator t = Tessellator.instance;
            t.startDrawing(GL11.GL_TRIANGLES);
            for (Orbit orbit : ORBITS) {
                double head = orbit.phase + time * orbit.speed;
                for (int i = 0; i <= SEGMENTS; i++) {
                    double angle = head - orbit.tail * stretch * i / SEGMENTS;
                    orbit.point(angle, POINTS, i * 3);
                    // Latitude circles: both position and tangent stay strictly horizontal.
                    double tx = -Math.sin(angle), tz = Math.cos(angle);
                    double vx = cx - POINTS[i * 3], vy = cy - POINTS[i * 3 + 1], vz = cz - POINTS[i * 3 + 2];
                    double sx = -tz * vy, sy = tz * vx - tx * vz, sz = tx * vy;
                    double length = Math.sqrt(sx * sx + sy * sy + sz * sz);
                    if (length < 1.0E-6) {
                        sx = rx;
                        sy = ry;
                        sz = rz;
                        length = 1;
                    }
                    SIDES[i * 3] = sx / length;
                    SIDES[i * 3 + 1] = sy / length;
                    SIDES[i * 3 + 2] = sz / length;
                }
                for (int i = 0; i < SEGMENTS; i++) {
                    // Zero-alpha outer edges give soft trails without textured billboard squares.
                    strip(t, i, -1, 0, orbit.width * 3, 0, .24F, fade, false);
                    strip(t, i, 0, 1, orbit.width * 3, .24F, 0, fade, false);
                    strip(t, i, -1, 0, orbit.width, 0, .8F, fade, true);
                    strip(t, i, 0, 1, orbit.width, .8F, 0, fade, true);
                }
                double size = orbit.width * (1 + .08 * Math.sin(time * 3 + orbit.phase));
                disc(t, rx, ry, rz, ux, uy, uz, size * 3.2, .77F, .44F, .78F, .42F * fade);
                disc(t, rx, ry, rz, ux, uy, uz, size, 1, .94F, .81F, .95F * fade);
            }
            t.draw();
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static void strip(Tessellator t, int i, double left, double right, double width, float leftAlpha,
        float rightAlpha, float fade, boolean core) {
        vertex(t, i, left * width, leftAlpha * fade, core);
        vertex(t, i + 1, left * width, leftAlpha * fade, core);
        vertex(t, i + 1, right * width, rightAlpha * fade, core);
        vertex(t, i, left * width, leftAlpha * fade, core);
        vertex(t, i + 1, right * width, rightAlpha * fade, core);
        vertex(t, i, right * width, rightAlpha * fade, core);
    }

    private static void vertex(Tessellator t, int i, double width, float alpha, boolean core) {
        float progress = i / (float) SEGMENTS;
        float strength = (1 - progress) * (1 - progress);
        double offset = width * (1 - .85 * progress);
        // Warm ivory head -> rosy middle -> violet tip, matching the spell icon.
        t.setColorRGBA_F(
            core ? 1 - .38F * progress : .72F,
            core ? .86F - .65F * progress : .27F,
            core ? .75F + .15F * progress : .77F,
            alpha * strength);
        t.addVertex(
            POINTS[i * 3] + SIDES[i * 3] * offset,
            POINTS[i * 3 + 1] + SIDES[i * 3 + 1] * offset,
            POINTS[i * 3 + 2] + SIDES[i * 3 + 2] * offset);
    }

    private static void disc(Tessellator t, double rx, double ry, double rz, double ux, double uy, double uz,
        double size, float red, float green, float blue, float alpha) {
        for (int i = 0; i < HEAD_SEGMENTS; i++) {
            t.setColorRGBA_F(red, green, blue, alpha);
            t.addVertex(POINTS[0], POINTS[1], POINTS[2]);
            t.setColorRGBA_F(red, green, blue, 0);
            for (int j = 0; j < 2; j++) {
                double angle = (i + j) * Math.PI * 2 / HEAD_SEGMENTS;
                double r = Math.cos(angle) * size, u = Math.sin(angle) * size;
                t.addVertex(POINTS[0] + rx * r + ux * u, POINTS[1] + ry * r + uy * u, POINTS[2] + rz * r + uz * u);
            }
        }
    }

    private static Orbit[] createOrbits() {
        Orbit[] result = new Orbit[COMET_COUNT];
        for (int i = 0; i < result.length; i++) result[i] = new Orbit(i);
        return result;
    }

    static final class Orbit {

        final double height, radius;
        final double phase, speed, tail, width;

        Orbit(int index) {
            // Evenly cover the shell's area, without bunching into a belt or crowding the poles.
            height = -.93 + 1.86 * (index + .5) / COMET_COUNT;
            radius = Math.sqrt(1.004 * 1.004 - height * height);
            phase = index * 2.39996323;
            speed = .6 + (index % 3) * .11;
            // Equal arc lengths at different latitudes; small individual streaks, not solid rings.
            tail = (.34 + (index % 3) * .07) / radius;
            width = .008 + (index % 3) * .002;
        }

        void point(double angle, double[] output, int offset) {
            output[offset] = radius * Math.cos(angle);
            output[offset + 1] = height;
            output[offset + 2] = radius * Math.sin(angle);
        }
    }

    private SpeedTimeComets() {}
}
