package industries.angelic.uraltezauber.client.render;

import java.nio.FloatBuffer;

import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/** Shared misty time membrane with spell-specific palettes, in the depth-tested post-composite pass. */
final class TimeBubbleSurface {

    private static final float[] SPHERE = ForcefieldSurface.createSphere();
    private static final SpellSurfaceProgram MATERIAL = new SpellSurfaceProgram("time_bubble", "time_bubble.vert");
    private static final FloatBuffer VIEW = BufferUtils.createFloatBuffer(16);

    static void draw(float fade, boolean fast, float formation, float rate) {
        float time = SoftProjectileRenderPass.INSTANCE.animationSeconds() * rate;
        // Carry the existing mist around the shell. At a full time stop the pattern stands still.
        if (!fast) GL11.glRotatef(time * 16, 0, 1, 0);
        float glow = BubbleFormation.glow(formation);
        boolean shader = MATERIAL.available();
        int previous = shader ? GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM) : 0;
        if (!shader) {
            VIEW.clear();
            GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, VIEW);
        }
        try {
            if (shader) {
                MATERIAL.bind(time, fade);
                MATERIAL.uniform("accelerated", fast ? 1 : 0);
                MATERIAL.uniform("formationGlow", glow);
            }
            for (int side = 0; side < 2; side++) {
                GL11.glCullFace(side == 0 ? GL11.GL_FRONT : GL11.GL_BACK);
                var t = Tessellator.instance;
                t.startDrawingQuads();
                t.setColorRGBA_F(1, 1, 1, 1);
                for (int i = 0; i < SPHERE.length; i += 3) {
                    float x = SPHERE[i], y = SPHERE[i + 1], z = SPHERE[i + 2];
                    if (!shader) {
                        // Shared membrane/rim if GL2 is unavailable. Matrix sampled only once per draw.
                        float nx = VIEW.get(0) * x + VIEW.get(4) * y + VIEW.get(8) * z;
                        float ny = VIEW.get(1) * x + VIEW.get(5) * y + VIEW.get(9) * z;
                        float nz = VIEW.get(2) * x + VIEW.get(6) * y + VIEW.get(10) * z;
                        float ex = nx + VIEW.get(12), ey = ny + VIEW.get(13), ez = nz + VIEW.get(14);
                        double length = Math.sqrt((nx * nx + ny * ny + nz * nz) * (ex * ex + ey * ey + ez * ez));
                        float facing = (float) Math
                            .min(1, Math.abs(nx * ex + ny * ey + nz * ez) / Math.max(1.0E-6, length));
                        float rim = (float) Math.pow(1 - facing, 3);
                        float haze = (float) (.5 + .25 * Math.sin(x * 9 + y * 6 + time * .08)
                            + .25 * Math.sin(y * 12 - z * 7 - time * .06));
                        float red = .25F + rim * .30F;
                        float green = .54F + rim * .28F;
                        float blue = .75F + rim * .24F;
                        if (fast) {
                            float violet = smoothstep(-.90F, .12F, y);
                            float rose = smoothstep(-.12F, .92F, y);
                            red = .16F + (.53F - .16F) * violet;
                            green = .36F + (.25F - .36F) * violet;
                            blue = .88F + (.79F - .88F) * violet;
                            red += (.94F - red) * rose;
                            green += (.25F - green) * rose;
                            blue += (.44F - blue) * rose;
                            red += (.94F - red) * rim * .55F;
                            green += (.87F - green) * rim * .55F;
                            blue += (1 - blue) * rim * .55F;
                        }
                        t.setColorRGBA_F(
                            red + (1 - red) * glow * .35F,
                            green + (1 - green) * glow * .35F,
                            blue + (1 - blue) * glow * .35F,
                            Math.min(.8F, .16F + haze * .07F + rim * .42F + glow * .16F) * fade);
                    }
                    t.addVertex(x, y, z);
                }
                t.draw();
            }
            if (fast) {
                if (shader) GL20.glUseProgram(0);
                SpeedTimeComets.draw(time, rate, fade * smoothstep(.35F, .95F, formation));
            }
        } finally {
            if (shader) GL20.glUseProgram(previous);
        }
    }

    private static float smoothstep(float low, float high, float value) {
        float fraction = Math.max(0, Math.min(1, (value - low) / (high - low)));
        return fraction * fraction * (3 - 2 * fraction);
    }

    private TimeBubbleSurface() {}
}
