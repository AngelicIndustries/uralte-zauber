package industries.angelic.uraltezauber.client.render;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;

import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

import com.google.common.io.ByteStreams;

import industries.angelic.uraltezauber.UralteZauber;

/**
 * A small, cached material used only in the post-composite soft-effects pass: a glass wall that bends and tints the
 * world behind it, then a glow along its edge.
 */
final class ForcefieldSurface {

    private static final float[] SPHERE = createSphere();
    private static final int SCENE_UNIT = 4, DEPTH_UNIT = 5;
    private static final IntBuffer VIEWPORT = BufferUtils.createIntBuffer(16);
    private static final FloatBuffer MODELVIEW = BufferUtils.createFloatBuffer(16);
    private static final float[] MODELVIEW_VALUES = new float[16];
    private static boolean initialized, depthCopyFailed;
    private static int program, refraction;
    private static int timeUniform, fadeUniform, impactUniform, backUniform, formationUniform;
    private static int viewportUniform, bendUniform, useDepthUniform, refractionFadeUniform;
    private static int greyUniform, refractionGreyUniform, splitUniform;
    private static final Capture SCENE = new Capture(GL11.GL_RGBA8, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE),
        DEPTH = new Capture(GL14.GL_DEPTH_COMPONENT24, GL11.GL_DEPTH_COMPONENT, GL11.GL_UNSIGNED_INT);

    private ForcefieldSurface() {}

    static void draw(float age, float fade, float impact, float formationGlow) {
        initialize();
        int previousProgram = program == 0 ? 0 : GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        try {
            if (refraction != 0) refract(fade);
            if (program != 0) {
                GL20.glUseProgram(program);
                GL20.glUniform1f(timeUniform, age / 20F);
                GL20.glUniform1f(fadeUniform, fade);
                GL20.glUniform1f(impactUniform, impact);
                GL20.glUniform1f(formationUniform, formationGlow);
                GL20.glUniform1f(greyUniform, GreyPulse.amount());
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

    /** Draws the side of the wall nearest the eye over a copy of the screen, bent. */
    private static void refract(float fade) {
        VIEWPORT.clear();
        GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT);
        int x = VIEWPORT.get(0), y = VIEWPORT.get(1), width = VIEWPORT.get(2), height = VIEWPORT.get(3);
        if (width <= 0 || height <= 0) return;
        MODELVIEW.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODELVIEW);
        MODELVIEW.get(MODELVIEW_VALUES);
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        try {
            SCENE.copy(SCENE_UNIT, x, y, width, height);
            boolean depth = false;
            if (!depthCopyFailed) {
                GL11.glGetError();
                DEPTH.copy(DEPTH_UNIT, x, y, width, height);
                int error = GL11.glGetError();
                if (error == GL11.GL_NO_ERROR) depth = true;
                else {
                    depthCopyFailed = true;
                    UralteZauber.LOG.warn(
                        "Could not copy the scene's depth (GL error {}); the forcefield refracts without it",
                        error);
                }
            }
            GL20.glUseProgram(refraction);
            GL20.glUniform4f(viewportUniform, x, y, width, height);
            // Screen heights the view through the wall shifts where the wall slants fully away, and how far the colours
            // part about it
            GL20.glUniform1f(
                bendUniform,
                (float) industries.angelic.uraltezauber.config.ClientConfig.forcefieldRefraction);
            GL20.glUniform1f(
                splitUniform,
                (float) industries.angelic.uraltezauber.config.ClientConfig.forcefieldColourSplit);
            GL20.glUniform1f(useDepthUniform, depth ? 1 : 0);
            GL20.glUniform1f(refractionFadeUniform, fade);
            GL20.glUniform1f(refractionGreyUniform, GreyPulse.amount());
            GL11.glCullFace(eyeInside(MODELVIEW_VALUES) ? GL11.GL_FRONT : GL11.GL_BACK);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            for (int i = 0; i < SPHERE.length; i += 3) t.addVertex(SPHERE[i], SPHERE[i + 1], SPHERE[i + 2]);
            t.draw();
        } finally {
            SCENE.unbind(SCENE_UNIT);
            DEPTH.unbind(DEPTH_UNIT);
            GL13.glActiveTexture(activeTexture);
        }
    }

    /** Whether the eye is inside the unit sphere this column-major model-view places and scales. */
    static boolean eyeInside(float[] modelView) {
        float radiusSq = modelView[0] * modelView[0] + modelView[1] * modelView[1] + modelView[2] * modelView[2];
        float distanceSq = modelView[12] * modelView[12] + modelView[13] * modelView[13]
            + modelView[14] * modelView[14];
        return distanceSq < radiusSq;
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
        program = link("forcefield.frag");
        if (program == 0) return;
        timeUniform = GL20.glGetUniformLocation(program, "time");
        fadeUniform = GL20.glGetUniformLocation(program, "fade");
        impactUniform = GL20.glGetUniformLocation(program, "impact");
        backUniform = GL20.glGetUniformLocation(program, "surfaceOpacity");
        formationUniform = GL20.glGetUniformLocation(program, "formationGlow");
        greyUniform = GL20.glGetUniformLocation(program, "grey");
        refraction = link("forcefield_refract.frag");
        if (refraction == 0) return;
        int previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        GL20.glUseProgram(refraction);
        GL20.glUniform1i(GL20.glGetUniformLocation(refraction, "scene"), SCENE_UNIT);
        GL20.glUniform1i(GL20.glGetUniformLocation(refraction, "sceneDepth"), DEPTH_UNIT);
        GL20.glUseProgram(previous);
        viewportUniform = GL20.glGetUniformLocation(refraction, "viewport");
        bendUniform = GL20.glGetUniformLocation(refraction, "bend");
        useDepthUniform = GL20.glGetUniformLocation(refraction, "useDepth");
        refractionFadeUniform = GL20.glGetUniformLocation(refraction, "fade");
        refractionGreyUniform = GL20.glGetUniformLocation(refraction, "grey");
        splitUniform = GL20.glGetUniformLocation(refraction, "split");
    }

    /** The program of the shared vertex shader and one fragment shader, or 0 when the driver refuses it. */
    private static int link(String fragmentFile) {
        int vertex = 0, fragment = 0, candidate = 0;
        try {
            vertex = compile(GL20.GL_VERTEX_SHADER, "forcefield.vert");
            fragment = compile(GL20.GL_FRAGMENT_SHADER, fragmentFile);
            candidate = GL20.glCreateProgram();
            GL20.glAttachShader(candidate, vertex);
            GL20.glAttachShader(candidate, fragment);
            GL20.glLinkProgram(candidate);
            if (GL20.glGetProgrami(candidate, GL20.GL_LINK_STATUS) == GL11.GL_FALSE)
                throw new IOException(GL20.glGetProgramInfoLog(candidate, 4096));
            int linked = candidate;
            candidate = 0;
            return linked;
        } catch (IOException | RuntimeException exception) {
            UralteZauber.LOG.warn("Forcefield shader {} unavailable; drawing without it", fragmentFile, exception);
            return 0;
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

    /** A texture the screen, as drawn so far, is copied into. */
    private static final class Capture {

        private final int internalFormat, format, type;
        private int texture, width, height;

        private Capture(int internalFormat, int format, int type) {
            this.internalFormat = internalFormat;
            this.format = format;
            this.type = type;
        }

        private void copy(int unit, int x, int y, int width, int height) {
            if (texture == 0) texture = GL11.glGenTextures();
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            if (this.width != width || this.height != height) {
                boolean depth = format == GL11.GL_DEPTH_COMPONENT;
                int filter = depth ? GL11.GL_NEAREST : GL11.GL_LINEAR;
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
                if (depth) GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_MODE, GL11.GL_NONE);
                GL11.glTexImage2D(
                    GL11.GL_TEXTURE_2D,
                    0,
                    internalFormat,
                    width,
                    height,
                    0,
                    format,
                    type,
                    (ByteBuffer) null);
                this.width = width;
                this.height = height;
            }
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, x, y, width, height);
        }

        private void unbind(int unit) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        }
    }
}
