package org.fentanylsolutions.uraltezauber.client.render;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.client.particle.ForcefieldShatterEffects;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * A forcefield breaking: a hole opens where the blow struck, cracks race from it across the whole bubble, and then it
 * bursts into curved pieces of itself that fly outwards, tumble and fall.
 */
public final class ForcefieldBreak {

    private static final ForcefieldBreak HANDLER = new ForcefieldBreak();
    private static final List<Break> ACTIVE = new ArrayList<>();
    private static final int CRACK_TICKS = 8, FLY_TICKS = 26;
    private static final int ROWS = 18, COLUMNS = 36;
    /** Each quad of the shell as four unit vectors, and its centre. */
    private static final double[][][] QUADS = new double[ROWS * COLUMNS][][];
    private static final double[][] CENTRES = new double[ROWS * COLUMNS][];

    static {
        for (int row = 0; row < ROWS; row++) for (int column = 0; column < COLUMNS; column++) {
            int index = row * COLUMNS + column;
            QUADS[index] = new double[][] { unit(row, column), unit(row + 1, column), unit(row + 1, column + 1),
                unit(row, column + 1) };
            CENTRES[index] = normalize(
                add(add(QUADS[index][0], QUADS[index][1]), add(QUADS[index][2], QUADS[index][3])));
        }
    }

    private static boolean registered;

    private ForcefieldBreak() {}

    /** Breaks a field of {@code radius} centred at x, y, z, struck at the given point on it. */
    public static void start(World world, double x, double y, double z, double radius, double impactX, double impactY,
        double impactZ) {
        if (!registered) {
            registered = true;
            MinecraftForge.EVENT_BUS.register(HANDLER);
            FMLCommonHandler.instance()
                .bus()
                .register(HANDLER);
        }
        double[] impact = normalize(new double[] { impactX - x, impactY - y, impactZ - z });
        if (Double.isNaN(impact[0])) impact = new double[] { 0, 1, 0 };
        ACTIVE.add(new Break(world, x, y, z, radius, impact));
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getMinecraft()
            .isGamePaused()) return;
        World world = Minecraft.getMinecraft().theWorld;
        for (Iterator<Break> it = ACTIVE.iterator(); it.hasNext();) {
            Break broken = it.next();
            if (broken.world != world || ++broken.age > CRACK_TICKS + FLY_TICKS) it.remove();
            else if (broken.age == CRACK_TICKS) broken.burst();
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        if (ACTIVE.isEmpty() || ShaderPackCompatibility.isShadowPass()) return;
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_LINE_BIT
                | GL11.GL_LIGHTING_BIT);
        GL11.glPushMatrix();
        try {
            OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            for (Break broken : ACTIVE) broken.render(event.partialTicks);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private static final class Break {

        private final World world;
        private final double x, y, z, radius;
        private final double[] impact;
        private final List<Crack> cracks = new ArrayList<>();
        private final List<Fragment> fragments = new ArrayList<>();
        private int age, forks;

        private Break(World world, double x, double y, double z, double radius, double[] impact) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = radius;
            this.impact = impact;
            Random random = new Random(world.rand.nextLong());
            int count = 6 + random.nextInt(4);
            for (int i = 0; i < count; i++)
                grow(random, impact, tangent(random, impact), 0, Math.PI * (0.6 + 0.4 * random.nextDouble()));
            shatterInto(random);
        }

        /** A crack wandering across the bubble from {@code start}, sometimes forking. */
        private void grow(Random random, double[] start, double[] heading, double delay, double length) {
            int steps = Math.max(4, (int) (length / 0.12));
            double step = length / steps;
            List<double[]> points = new ArrayList<>();
            double[] at = start;
            points.add(at);
            for (int i = 0; i < steps; i++) {
                heading = rotate(heading, at, (random.nextDouble() - 0.5) * 0.7);
                at = normalize(rotate(at, normalize(cross(at, heading)), step));
                heading = normalize(subtract(heading, scale(at, dot(heading, at))));
                points.add(at);
                if (forks < 30 && random.nextDouble() < 0.1 && ++forks > 0) grow(
                    random,
                    at,
                    rotate(heading, at, (random.nextBoolean() ? 1 : -1) * (0.5 + random.nextDouble() * 0.6)),
                    delay + (1 - delay) * (i + 1) / steps,
                    (length - step * i) * 0.5);
            }
            cracks.add(new Crack(points.toArray(new double[0][]), delay));
        }

        /** Splits the shell into curved pieces around random seeds. */
        private void shatterInto(Random random) {
            int seeds = (int) Math.max(18, Math.min(80, Math.round(3 * radius * radius)));
            double[][] centres = new double[seeds][];
            for (int i = 0; i < seeds; i++) centres[i] = onSphere(random);
            List<List<Integer>> owned = new ArrayList<>();
            for (int i = 0; i < seeds; i++) owned.add(new ArrayList<>());
            for (int quad = 0; quad < QUADS.length; quad++) {
                int best = 0;
                double closest = -2;
                for (int i = 0; i < seeds; i++) {
                    double d = dot(CENTRES[quad], centres[i]);
                    if (d > closest) {
                        closest = d;
                        best = i;
                    }
                }
                owned.get(best)
                    .add(quad);
            }
            for (int i = 0; i < seeds; i++) if (!owned.get(i)
                .isEmpty()) {
                    double[] direction = new double[3];
                    for (int quad : owned.get(i)) direction = add(direction, CENTRES[quad]);
                    direction = normalize(direction);
                    // Pieces near the blow fly hardest
                    double speed = (0.1 + 0.18 * random.nextDouble()) * (1 + 0.6 * Math.max(0, dot(direction, impact)));
                    fragments.add(
                        new Fragment(
                            owned.get(i)
                                .stream()
                                .mapToInt(Integer::intValue)
                                .toArray(),
                            direction,
                            scale(direction, speed),
                            onSphere(random),
                            (random.nextDouble() - 0.5) * 0.35));
                }
        }

        private void burst() {
            double hx = x + impact[0] * radius, hy = y + impact[1] * radius, hz = z + impact[2] * radius;
            ForcefieldShatterEffects.spawnBurst(world, hx, hy, hz, x, y, z, radius);
            world.playSound(x, y + 1, z, "dig.glass", 2, 1, false);
            world.playSound(x, y + 1, z, "random.explode", 0.4F, 1.8F, false);
        }

        private void render(float partial) {
            double ox = x - RenderManager.renderPosX, oy = y - RenderManager.renderPosY,
                oz = z - RenderManager.renderPosZ;
            if (age < CRACK_TICKS) renderCracking((age + partial) / CRACK_TICKS, ox, oy, oz);
            else renderFlying((age - CRACK_TICKS + partial) / FLY_TICKS, ox, oy, oz);
        }

        private double holeAngle(double progress) {
            return 0.12 + 0.45 * progress;
        }

        private void renderCracking(double progress, double ox, double oy, double oz) {
            double hole = Math.cos(holeAngle(progress));
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setColorRGBA_F(0.45F, 0.78F, 1, (float) (0.16 + 0.12 * progress));
            for (int quad = 0; quad < QUADS.length; quad++) {
                if (dot(CENTRES[quad], impact) > hole) continue;
                for (double[] corner : QUADS[quad])
                    t.addVertex(ox + corner[0] * radius, oy + corner[1] * radius, oz + corner[2] * radius);
            }
            t.draw();
            GL11.glLineWidth(2.5F);
            // The hole's glowing rim
            double[] across = tangent(new Random(17), impact), along = cross(impact, across);
            double rim = holeAngle(progress), lift = radius * 1.004;
            t.startDrawing(GL11.GL_LINE_LOOP);
            t.setColorRGBA_F(1, 1, 1, 0.95F);
            for (int i = 0; i < 40; i++) {
                double a = Math.PI * 2 * i / 40;
                double[] at = normalize(
                    add(
                        scale(impact, Math.cos(rim)),
                        scale(add(scale(across, Math.cos(a)), scale(along, Math.sin(a))), Math.sin(rim))));
                t.addVertex(ox + at[0] * lift, oy + at[1] * lift, oz + at[2] * lift);
            }
            t.draw();
            // The cracks, racing outwards
            double reveal = 1 - Math.pow(1 - progress, 2);
            t.startDrawing(GL11.GL_LINES);
            t.setColorRGBA_F(1, 1, 1, 0.9F);
            for (Crack crack : cracks) {
                double shown = (reveal - crack.delay) / (1 - crack.delay);
                if (shown <= 0) continue;
                int segments = (int) Math.min(crack.points.length - 1, Math.ceil(shown * (crack.points.length - 1)));
                for (int i = 0; i < segments; i++) {
                    double[] a = crack.points[i], b = crack.points[i + 1];
                    t.addVertex(ox + a[0] * lift, oy + a[1] * lift, oz + a[2] * lift);
                    t.addVertex(ox + b[0] * lift, oy + b[1] * lift, oz + b[2] * lift);
                }
            }
            t.draw();
        }

        private void renderFlying(double progress, double ox, double oy, double oz) {
            double ticks = progress * FLY_TICKS, hole = Math.cos(holeAngle(1));
            float alpha = (float) (0.3 * (1 - progress));
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setColorRGBA_F(0.55F, 0.85F, 1, alpha);
            for (Fragment piece : fragments) {
                double[] centre = scale(piece.direction, radius);
                double[] shift = add(scale(piece.velocity, ticks), new double[] { 0, -0.02 * ticks * ticks, 0 });
                double angle = piece.spin * ticks;
                for (int quad : piece.quads) {
                    if (dot(CENTRES[quad], impact) > hole) continue;
                    for (double[] corner : QUADS[quad]) {
                        double[] local = subtract(scale(corner, radius), centre);
                        double[] turned = add(add(centre, rotate(local, piece.axis, angle)), shift);
                        t.addVertex(ox + turned[0], oy + turned[1], oz + turned[2]);
                    }
                }
            }
            t.draw();
        }
    }

    private static final class Crack {

        private final double[][] points;
        private final double delay;

        private Crack(double[][] points, double delay) {
            this.points = points;
            this.delay = delay;
        }
    }

    private static final class Fragment {

        private final int[] quads;
        private final double[] direction, velocity, axis;
        private final double spin;

        private Fragment(int[] quads, double[] direction, double[] velocity, double[] axis, double spin) {
            this.quads = quads;
            this.direction = direction;
            this.velocity = velocity;
            this.axis = axis;
            this.spin = spin;
        }
    }

    private static double[] unit(int row, int column) {
        double latitude = -Math.PI / 2 + Math.PI * row / ROWS, longitude = Math.PI * 2 * column / COLUMNS;
        return new double[] { Math.cos(latitude) * Math.cos(longitude), Math.sin(latitude),
            Math.cos(latitude) * Math.sin(longitude) };
    }

    private static double[] onSphere(Random random) {
        double yaw = random.nextDouble() * Math.PI * 2, pitch = Math.acos(random.nextDouble() * 2 - 1);
        return new double[] { Math.sin(pitch) * Math.cos(yaw), Math.cos(pitch), Math.sin(pitch) * Math.sin(yaw) };
    }

    /** A random direction along the sphere's surface at {@code at}. */
    private static double[] tangent(Random random, double[] at) {
        double[] any = Math.abs(at[1]) < 0.9 ? new double[] { 0, 1, 0 } : new double[] { 1, 0, 0 };
        double[] first = normalize(cross(at, any)), second = cross(at, first);
        double a = random.nextDouble() * Math.PI * 2;
        return add(scale(first, Math.cos(a)), scale(second, Math.sin(a)));
    }

    /** Rodrigues' rotation of {@code v} about the unit {@code axis}. */
    private static double[] rotate(double[] v, double[] axis, double angle) {
        double cos = Math.cos(angle), sin = Math.sin(angle);
        return add(add(scale(v, cos), scale(cross(axis, v), sin)), scale(axis, dot(axis, v) * (1 - cos)));
    }

    private static double[] add(double[] a, double[] b) {
        return new double[] { a[0] + b[0], a[1] + b[1], a[2] + b[2] };
    }

    private static double[] subtract(double[] a, double[] b) {
        return new double[] { a[0] - b[0], a[1] - b[1], a[2] - b[2] };
    }

    private static double[] scale(double[] a, double s) {
        return new double[] { a[0] * s, a[1] * s, a[2] * s };
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] { a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0] };
    }

    private static double[] normalize(double[] a) {
        double length = Math.sqrt(dot(a, a));
        return length < 1.0E-12 ? new double[] { Double.NaN, Double.NaN, Double.NaN } : scale(a, 1 / length);
    }
}
