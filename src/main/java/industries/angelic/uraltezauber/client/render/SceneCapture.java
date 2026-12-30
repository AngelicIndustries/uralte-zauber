package industries.angelic.uraltezauber.client.render;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;

import industries.angelic.uraltezauber.UralteZauber;

/** Scratch textures shared by refractive surfaces drawn one at a time in the soft-effects pass. */
final class SceneCapture {

    private static final int SCENE_UNIT = 4, DEPTH_UNIT = 5;
    private static final IntBuffer VIEWPORT = BufferUtils.createIntBuffer(16);
    private static final Capture SCENE = new Capture(GL11.GL_RGBA8, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE),
        DEPTH = new Capture(GL14.GL_DEPTH_COMPONENT24, GL11.GL_DEPTH_COMPONENT, GL11.GL_UNSIGNED_INT);
    private static boolean depthCopyFailed, colourWarning;
    private static int activeTexture;

    private SceneCapture() {}

    static void samplers(int program) {
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "scene"), SCENE_UNIT);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "sceneDepth"), DEPTH_UNIT);
    }

    /** The material must be bound. Always call release in a finally block, even when the copy fails. */
    static boolean bind(int viewportUniform, int useDepthUniform, boolean requireDepth) {
        VIEWPORT.clear();
        GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT);
        int x = VIEWPORT.get(0), y = VIEWPORT.get(1), width = VIEWPORT.get(2), height = VIEWPORT.get(3);
        GL20.glUniform4f(viewportUniform, x, y, Math.max(1, width), Math.max(1, height));
        GL20.glUniform1f(useDepthUniform, 0);
        if (width <= 0 || height <= 0 || (requireDepth && depthCopyFailed)) return false;
        activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        try {
            GL11.glGetError();
            SCENE.copy(SCENE_UNIT, x, y, width, height);
            int error = GL11.glGetError();
            if (error != GL11.GL_NO_ERROR) {
                if (!colourWarning)
                    UralteZauber.LOG.warn("Could not copy the scene for refraction (GL error {})", error);
                colourWarning = true;
                return false;
            }
            if (!depthCopyFailed) {
                DEPTH.copy(DEPTH_UNIT, x, y, width, height);
                error = GL11.glGetError();
                if (error == GL11.GL_NO_ERROR) GL20.glUniform1f(useDepthUniform, 1);
                else {
                    depthCopyFailed = true;
                    UralteZauber.LOG.warn("Could not copy the scene's depth for refraction (GL error {})", error);
                }
            }
            return !requireDepth || !depthCopyFailed;
        } finally {
            GL13.glActiveTexture(activeTexture);
        }
    }

    static void release() {
        if (!SCENE.bound) return;
        try {
            SCENE.restore(SCENE_UNIT);
            DEPTH.restore(DEPTH_UNIT);
        } finally {
            GL13.glActiveTexture(activeTexture);
        }
    }

    /** A texture the screen, as drawn so far, is copied into. */
    private static final class Capture {

        private final int internalFormat, format, type;
        private int texture, width, height, previous;
        private boolean bound;

        private Capture(int internalFormat, int format, int type) {
            this.internalFormat = internalFormat;
            this.format = format;
            this.type = type;
        }

        private void copy(int unit, int x, int y, int width, int height) {
            if (texture == 0) texture = GL11.glGenTextures();
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
            previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            bound = true;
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

        private void restore(int unit) {
            if (!bound) return;
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previous);
            bound = false;
        }
    }
}
