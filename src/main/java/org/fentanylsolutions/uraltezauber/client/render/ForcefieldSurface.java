package org.fentanylsolutions.uraltezauber.client.render;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import net.minecraft.client.renderer.Tessellator;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

import com.google.common.io.ByteStreams;

/** A small, cached material used only in the post-composite soft-effects pass. */
final class ForcefieldSurface {

    private static final float[] SPHERE = createSphere();
    private static boolean initialized;
    private static int program;
    private static int timeUniform, fadeUniform, impactUniform, backUniform, formationUniform;

    private ForcefieldSurface() {}

    static void draw(float age, float fade, float impact, float formationGlow) {
        initialize();
        int previousProgram = program == 0 ? 0 : GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        try {
            if (program != 0) {
                GL20.glUseProgram(program);
                GL20.glUniform1f(timeUniform, age / 20F);
                GL20.glUniform1f(fadeUniform, fade);
                GL20.glUniform1f(impactUniform, impact);
                GL20.glUniform1f(formationUniform, formationGlow);
            }
            // Far surface first, then near surface; both visible from inside.
            GL11.glCullFace(GL11.GL_FRONT);
            drawShell(true, age, fade, impact, formationGlow);
            GL11.glCullFace(GL11.GL_BACK);
            drawShell(false, age, fade, impact, formationGlow);
        } finally {
            if (program != 0) GL20.glUseProgram(previousProgram);
        }
    }

    private static void drawShell(boolean back, float age, float fade, float impact, float formationGlow) {
        if (program != 0) GL20.glUniform1f(backUniform, back ? 0.55F : 1);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(1, 1, 1, 1);
        for (int i = 0; i < SPHERE.length; i += 3) {
            float x = SPHERE[i], y = SPHERE[i + 1], z = SPHERE[i + 2];
            // A graceful fixed-function fallback on pre-GL2 hardware or shader
            // compile failure, without rebuilding the mesh or loading textures.
            if (program == 0) {
                float wave = (float) (0.5 + 0.5 * Math.sin(y * 14 - age * 0.07 + x * 3));
                float alpha = (0.08F + wave * wave * 0.14F + impact * 0.18F + formationGlow * .24F) * fade
                    * (back ? 0.55F : 1);
                t.setColorRGBA_F(0.3F + wave * 0.2F + formationGlow * .25F, 0.55F + wave * 0.3F, 1, alpha);
            }
            t.addVertex(x, y, z);
        }
        t.draw();
    }

    private static void initialize() {
        if (initialized) return;
        initialized = true;
        if (!GLContext.getCapabilities().OpenGL20) return;
        int vertex = 0, fragment = 0, candidate = 0;
        try {
            vertex = compile(GL20.GL_VERTEX_SHADER, "forcefield.vert");
            fragment = compile(GL20.GL_FRAGMENT_SHADER, "forcefield.frag");
            candidate = GL20.glCreateProgram();
            GL20.glAttachShader(candidate, vertex);
            GL20.glAttachShader(candidate, fragment);
            GL20.glLinkProgram(candidate);
            if (GL20.glGetProgrami(candidate, GL20.GL_LINK_STATUS) == GL11.GL_FALSE)
                throw new IOException(GL20.glGetProgramInfoLog(candidate, 4096));
            timeUniform = GL20.glGetUniformLocation(candidate, "time");
            fadeUniform = GL20.glGetUniformLocation(candidate, "fade");
            impactUniform = GL20.glGetUniformLocation(candidate, "impact");
            backUniform = GL20.glGetUniformLocation(candidate, "surfaceOpacity");
            formationUniform = GL20.glGetUniformLocation(candidate, "formationGlow");
            program = candidate;
            candidate = 0;
        } catch (IOException | RuntimeException exception) {
            UralteZauber.LOG
                .warn("Forcefield surface shader unavailable; using the fixed-function material", exception);
        } finally {
            if (candidate != 0) GL20.glDeleteProgram(candidate);
            if (vertex != 0) GL20.glDeleteShader(vertex);
            if (fragment != 0) GL20.glDeleteShader(fragment);
        }
    }

    private static int compile(int type, String file) throws IOException {
        String source;
        try (InputStream stream = ForcefieldSurface.class.getResourceAsStream("/assets/uraltezauber/shaders/" + file)) {
            if (stream == null) throw new IOException("Missing forcefield shader: " + file);
            source = new String(ByteStreams.toByteArray(stream), StandardCharsets.UTF_8);
        }
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetShaderInfoLog(shader, 4096);
            GL20.glDeleteShader(shader);
            throw new IOException(file + ": " + log);
        }
        return shader;
    }

    static float[] createSphere() {
        int rows = 32, columns = 64, index = 0;
        float[] vertices = new float[rows * columns * 12];
        for (int row = 0; row < rows; row++) for (int column = 0; column < columns; column++) {
            for (int corner = 0; corner < 4; corner++) {
                // Counter-clockwise as seen from outside, including both poles.
                int lat = row + (corner == 1 || corner == 2 ? 1 : 0), lon = column + (corner >= 2 ? 1 : 0);
                double latitude = -Math.PI / 2 + Math.PI * lat / rows, longitude = Math.PI * 2 * lon / columns;
                vertices[index++] = (float) (Math.cos(latitude) * Math.cos(longitude));
                vertices[index++] = (float) Math.sin(latitude);
                vertices[index++] = (float) (Math.cos(latitude) * Math.sin(longitude));
            }
        }
        return vertices;
    }
}
