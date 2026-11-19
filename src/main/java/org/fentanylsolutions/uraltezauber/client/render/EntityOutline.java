package org.fentanylsolutions.uraltezauber.client.render;

import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;
import org.lwjgl.util.glu.GLU;

import com.google.common.io.ByteStreams;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Outlines around one creature at a time, drawn from its silhouette in a framebuffer of its own. {@link #glow} is
 * Minecraft 1.9's Glowing, a plain white rim seen through walls. {@link #magic} is a broad white rim with light flowing
 * along it, which blocks in front of the creature hide; its width is found in two passes, across and then down.
 */
public final class EntityOutline {

    private static final EntityOutline INSTANCE = new EntityOutline();
    /** How far each rim reaches beyond the silhouette, in pixels, with a little to spare; as in the shaders. */
    private static final int GLOW_REACH = 6, MAGIC_REACH = 17;
    /** Texture unit for the copy of the scene's depth; units 0 and 1 belong to the creature and the lightmap. */
    private static final int DEPTH_UNIT = 2;

    private static Framebuffer silhouette, spread;
    private static boolean initialized, drawing;
    private static int glowProgram, magicProgram, spreadProgram, silhouetteProgram;
    private static int sceneDepth, sceneDepthWidth, sceneDepthHeight;
    private static boolean depthCopyFailed;
    private static final FloatBuffer MODELVIEW = BufferUtils.createFloatBuffer(16),
        PROJECTION = BufferUtils.createFloatBuffer(16), WINDOW = BufferUtils.createFloatBuffer(3);
    private static final IntBuffer VIEWPORT = BufferUtils.createIntBuffer(16);

    private EntityOutline() {}

    /** Minecraft 1.9's Glowing: a soft white rim, seen through walls. Call during {@code RenderWorldLastEvent}. */
    public static void glow(EntityLivingBase living, float partial, float strength) {
        initialize();
        if (glowProgram == 0 || !OpenGlHelper.isFramebufferEnabled()) return;
        draw(living, partial, false, glowProgram, strength, 0);
    }

    /** A broad magical rim that blocks in front of the creature hide. Call during {@code RenderWorldLastEvent}. */
    public static void magic(EntityLivingBase living, float partial, float strength, float time) {
        magic(living, partial, strength, time, 1, 1, 1);
    }

    /** {@link #magic(EntityLivingBase, float, float, float)} in a colour of its own. */
    public static void magic(EntityLivingBase living, float partial, float strength, float time, float red, float green,
        float blue) {
        initialize();
        if (magicProgram == 0 || spreadProgram == 0
            || silhouetteProgram == 0
            || depthCopyFailed
            || !OpenGlHelper.isFramebufferEnabled()) return;
        tint[0] = red;
        tint[1] = green;
        tint[2] = blue;
        draw(living, partial, true, magicProgram, strength, time);
    }

    /** The colour of the magical rim being drawn. */
    private static final float[] tint = { 1, 1, 1 };

    private static void draw(EntityLivingBase living, float partial, boolean occluded, int program, float strength,
        float time) {
        Minecraft minecraft = Minecraft.getMinecraft();
        Render render = RenderManager.instance.getEntityRenderObject(living);
        if (render == null) return;
        int width = minecraft.displayWidth, height = minecraft.displayHeight;
        Area area = screenArea(living, partial, width, height, occluded ? MAGIC_REACH : GLOW_REACH);
        if (area == null) return;
        silhouette = sized(silhouette, width, height, true);
        silhouette.setFramebufferColor(0, 0, 0, 0);
        if (occluded) {
            spread = sized(spread, width, height, false);
            // Cleared to "nothing near", for the rows the first pass does not reach
            spread.setFramebufferColor(1, 1, 1, 1);
        }

        int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            if (occluded && !copySceneDepth(width, height)) return;
            silhouette.framebufferClear();
            silhouette.bindFramebuffer(true);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(true);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
            GL11.glColor4f(1, 1, 1, 1);
            if (occluded) {
                GL20.glUseProgram(silhouetteProgram);
                GL20.glUniform1i(GL20.glGetUniformLocation(silhouetteProgram, "entityTexture"), 0);
                GL20.glUniform1i(GL20.glGetUniformLocation(silhouetteProgram, "sceneDepth"), DEPTH_UNIT);
                GL20.glUniform2f(GL20.glGetUniformLocation(silhouetteProgram, "screenSize"), width, height);
                bindSceneDepth();
            } else GL20.glUseProgram(0);
            drawing = true;
            try {
                double x = lerp(living.lastTickPosX, living.posX, partial) - RenderManager.renderPosX,
                    y = lerp(living.lastTickPosY, living.posY, partial) - RenderManager.renderPosY,
                    z = lerp(living.lastTickPosZ, living.posZ, partial) - RenderManager.renderPosZ;
                float yaw = living.prevRotationYaw + (living.rotationYaw - living.prevRotationYaw) * partial;
                render.doRender(living, x, y, z, yaw, partial);
            } catch (RuntimeException e) {
                // A renderer that needs its usual state just goes without an outline
            } finally {
                drawing = false;
            }
            if (occluded) spreadAcross(area, width, height);
            minecraft.getFramebuffer()
                .bindFramebuffer(true);
            composite(program, area, width, height, occluded, strength, time);
        } finally {
            GL11.glPopAttrib();
            GL20.glUseProgram(previousProgram);
            GL13.glActiveTexture(activeTexture);
        }
    }

    /** The rim, over the part of the screen around the creature, on top of everything but what the shader hides. */
    private static void composite(int program, Area area, int width, int height, boolean occluded, float strength,
        float time) {
        pushScreen(width, height);
        try {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            if (occluded) OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
            else OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            if (occluded) bindSceneDepth();
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            Framebuffer source = occluded ? spread : silhouette;
            source.bindFramebufferTexture();
            GL20.glUseProgram(program);
            GL20.glUniform1i(GL20.glGetUniformLocation(program, occluded ? "spread" : "silhouette"), 0);
            GL20.glUniform2f(
                GL20.glGetUniformLocation(program, "texel"),
                1F / silhouette.framebufferTextureWidth,
                1F / silhouette.framebufferTextureHeight);
            // The framebuffer's texture may be a power of two, larger than the screen
            GL20.glUniform2f(
                GL20.glGetUniformLocation(program, "silhouetteScale"),
                (float) silhouette.framebufferWidth / silhouette.framebufferTextureWidth,
                (float) silhouette.framebufferHeight / silhouette.framebufferTextureHeight);
            GL20.glUniform1f(GL20.glGetUniformLocation(program, "strength"), strength);
            if (occluded) {
                GL20.glUniform1i(GL20.glGetUniformLocation(program, "sceneDepth"), DEPTH_UNIT);
                GL20.glUniform2f(GL20.glGetUniformLocation(program, "screenSize"), width, height);
                GL20.glUniform1f(GL20.glGetUniformLocation(program, "time"), time);
                GL20.glUniform1f(GL20.glGetUniformLocation(program, "entityDepth"), area.nearestDepth);
                GL20.glUniform3f(GL20.glGetUniformLocation(program, "tint"), tint[0], tint[1], tint[2]);
            }
            quad(area, width, height);
            source.unbindFramebufferTexture();
        } finally {
            popScreen();
        }
    }

    /** The first pass of the magical rim: along each row, how far the nearest silhouette pixel is. */
    private static void spreadAcross(Area area, int width, int height) {
        spread.framebufferClear();
        spread.bindFramebuffer(true);
        pushScreen(width, height);
        try {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            silhouette.bindFramebufferTexture();
            GL20.glUseProgram(spreadProgram);
            GL20.glUniform1i(GL20.glGetUniformLocation(spreadProgram, "silhouette"), 0);
            GL20.glUniform2f(
                GL20.glGetUniformLocation(spreadProgram, "texel"),
                1F / silhouette.framebufferTextureWidth,
                1F / silhouette.framebufferTextureHeight);
            GL20.glUniform2f(
                GL20.glGetUniformLocation(spreadProgram, "silhouetteScale"),
                (float) silhouette.framebufferWidth / silhouette.framebufferTextureWidth,
                (float) silhouette.framebufferHeight / silhouette.framebufferTextureHeight);
            quad(area, width, height);
            silhouette.unbindFramebufferTexture();
        } finally {
            popScreen();
        }
    }

    private static Framebuffer sized(Framebuffer buffer, int width, int height, boolean depth) {
        if (buffer == null) return new Framebuffer(width, height, depth);
        if (buffer.framebufferWidth != width || buffer.framebufferHeight != height)
            buffer.createBindFramebuffer(width, height);
        return buffer;
    }

    /** Window pixels, from the bottom left, as the drawing space. */
    private static void pushScreen(int width, int height) {
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glOrtho(0, width, 0, height, -1, 1);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
    }

    private static void popScreen() {
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPopMatrix();
    }

    private static void quad(Area area, int width, int height) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        quadVertex(t, area.left, area.bottom, width, height);
        quadVertex(t, area.right, area.bottom, width, height);
        quadVertex(t, area.right, area.top, width, height);
        quadVertex(t, area.left, area.top, width, height);
        t.draw();
    }

    private static void quadVertex(Tessellator t, int x, int y, int width, int height) {
        t.addVertexWithUV(x, y, 0, (double) x / width, (double) y / height);
    }

    /** Where on screen the creature is, in window pixels, and the depth of its nearest corner. */
    private static final class Area {

        private final int left, bottom, right, top;
        private final float nearestDepth;

        private Area(int left, int bottom, int right, int top, float nearestDepth) {
            this.left = left;
            this.bottom = bottom;
            this.right = right;
            this.top = top;
            this.nearestDepth = nearestDepth;
        }
    }

    /**
     * The creature's box on screen, widened by the rim's reach, with the depth of its nearest corner. The whole screen,
     * at no depth, when the box reaches behind the camera; {@code null} when it is off screen.
     */
    private static Area screenArea(EntityLivingBase living, float partial, int width, int height, int reach) {
        MODELVIEW.clear();
        PROJECTION.clear();
        VIEWPORT.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODELVIEW);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, PROJECTION);
        GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT);
        double dx = lerp(living.lastTickPosX, living.posX, partial) - living.posX - RenderManager.renderPosX,
            dy = lerp(living.lastTickPosY, living.posY, partial) - living.posY - RenderManager.renderPosY,
            dz = lerp(living.lastTickPosZ, living.posZ, partial) - living.posZ - RenderManager.renderPosZ;
        // Limbs and heads swing a little past the collision box
        AxisAlignedBB box = living.boundingBox.expand(0.4, 0.4, 0.4);
        Area full = new Area(0, 0, width, height, 0);
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        float nearest = 1;
        for (int corner = 0; corner < 8; corner++) {
            float x = (float) ((corner & 1) == 0 ? box.minX + dx : box.maxX + dx),
                y = (float) ((corner & 2) == 0 ? box.minY + dy : box.maxY + dy),
                z = (float) ((corner & 4) == 0 ? box.minZ + dz : box.maxZ + dz);
            WINDOW.clear();
            if (!GLU.gluProject(x, y, z, MODELVIEW, PROJECTION, VIEWPORT, WINDOW)) return full;
            float wz = WINDOW.get(2);
            if (wz < 0 || wz > 1) return full;
            nearest = Math.min(nearest, wz);
            minX = Math.min(minX, WINDOW.get(0));
            maxX = Math.max(maxX, WINDOW.get(0));
            minY = Math.min(minY, WINDOW.get(1));
            maxY = Math.max(maxY, WINDOW.get(1));
        }
        int left = Math.max(0, (int) Math.floor(minX) - reach), bottom = Math.max(0, (int) Math.floor(minY) - reach),
            right = Math.min(width, (int) Math.ceil(maxX) + reach),
            top = Math.min(height, (int) Math.ceil(maxY) + reach);
        return left >= right || bottom >= top ? null : new Area(left, bottom, right, top, nearest);
    }

    /** Copies the scene's depth, as drawn so far, into a texture the shaders can read. */
    private static boolean copySceneDepth(int width, int height) {
        if (sceneDepth == 0) sceneDepth = GL11.glGenTextures();
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + DEPTH_UNIT);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, sceneDepth);
        if (sceneDepthWidth != width || sceneDepthHeight != height) {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_MODE, GL11.GL_NONE);
            GL11.glTexImage2D(
                GL11.GL_TEXTURE_2D,
                0,
                GL14.GL_DEPTH_COMPONENT24,
                width,
                height,
                0,
                GL11.GL_DEPTH_COMPONENT,
                GL11.GL_UNSIGNED_INT,
                (IntBuffer) null);
            sceneDepthWidth = width;
            sceneDepthHeight = height;
        }
        GL11.glGetError();
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
        int error = GL11.glGetError();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        if (error != GL11.GL_NO_ERROR) {
            depthCopyFailed = true;
            UralteZauber.LOG.warn("Could not copy the scene's depth (GL error {}); magical outlines are off", error);
            return false;
        }
        return true;
    }

    private static void bindSceneDepth() {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + DEPTH_UNIT);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, sceneDepth);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    /** No name tag in a silhouette. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onSpecials(RenderLivingEvent.Specials.Pre event) {
        if (drawing) event.setCanceled(true);
    }

    private static void initialize() {
        if (initialized) return;
        initialized = true;
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        if (!GLContext.getCapabilities().OpenGL20) return;
        glowProgram = link("outline.vert", "glow_outline.frag");
        magicProgram = link("outline.vert", "magic_outline.frag");
        spreadProgram = link("outline.vert", "magic_outline_spread.frag");
        silhouetteProgram = link("outline_silhouette.vert", "outline_silhouette.frag");
    }

    private static int link(String vertexFile, String fragmentFile) {
        int vertex = 0, fragment = 0, candidate = 0;
        try {
            vertex = compile(GL20.GL_VERTEX_SHADER, vertexFile);
            fragment = compile(GL20.GL_FRAGMENT_SHADER, fragmentFile);
            candidate = GL20.glCreateProgram();
            GL20.glAttachShader(candidate, vertex);
            GL20.glAttachShader(candidate, fragment);
            GL20.glLinkProgram(candidate);
            if (GL20.glGetProgrami(candidate, GL20.GL_LINK_STATUS) == GL11.GL_FALSE)
                throw new IOException(GL20.glGetProgramInfoLog(candidate, 4096));
            int program = candidate;
            candidate = 0;
            return program;
        } catch (IOException | RuntimeException exception) {
            UralteZauber.LOG.warn("Outline shader {} unavailable", fragmentFile, exception);
            return 0;
        } finally {
            if (candidate != 0) GL20.glDeleteProgram(candidate);
            if (vertex != 0) GL20.glDeleteShader(vertex);
            if (fragment != 0) GL20.glDeleteShader(fragment);
        }
    }

    private static int compile(int type, String file) throws IOException {
        String source;
        try (InputStream stream = EntityOutline.class.getResourceAsStream("/assets/uraltezauber/shaders/" + file)) {
            if (stream == null) throw new IOException("Missing outline shader: " + file);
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

    private static double lerp(double from, double to, float partial) {
        return from + (to - from) * partial;
    }
}
