package industries.angelic.uraltezauber.client.render;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GLContext;

import com.google.common.io.ByteStreams;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;

/**
 * Copies of textures turned partly grey, bound in their place while a spell a sneaking click would let go is drawn.
 * Once a frame, before anything of the world is drawn, each copy in use is drawn afresh from its texture on the GPU,
 * so an animated sprite moves in its copy as it does in the texture.
 */
@SideOnly(Side.CLIENT)
public final class GreyTextures implements IResourceManagerReloadListener {

    /** Mipmap levels a copy has at most, as many as the game makes. */
    private static final int MAX_LEVELS = 5;
    /** Frames a copy is kept up after it was last bound. */
    private static final int KEPT_FRAMES = 40;

    private static final Map<ResourceLocation, Copy> COPIES = new HashMap<>();
    private static int program, amountLocation, framebuffer;
    private static boolean initialized;
    private static long frame;

    /** The copy of one texture: its GL id, its size and mipmaps, and when it was last bound. */
    private static final class Copy {

        private final ResourceLocation location;
        private int id, width, height, levels;
        private long boundFrame;
        private boolean ready;

        private Copy(ResourceLocation location) {
            this.location = location;
        }
    }

    public static void init() {
        ((IReloadableResourceManager) Minecraft.getMinecraft()
            .getResourceManager()).registerReloadListener(new GreyTextures());
    }

    @Override
    public void onResourceManagerReload(IResourceManager manager) {
        for (Copy copy : COPIES.values()) if (copy.id != 0) GL11.glDeleteTextures(copy.id);
        COPIES.clear();
    }

    /**
     * The GL id of the grey copy of the texture at {@code location}, or 0 until one has been drawn: it is first drawn
     * at the start of the next frame.
     */
    public static int copyOf(ResourceLocation location) {
        if (!available()) return 0;
        Copy copy = COPIES.computeIfAbsent(location, Copy::new);
        copy.boundFrame = frame;
        return copy.ready ? copy.id : 0;
    }

    /** Draws every copy in use afresh, turned grey by {@code amount}; called before the world is drawn. */
    public static void refresh(float amount) {
        frame++;
        if (amount <= 0 || COPIES.isEmpty() || !available()) return;
        TextureManager manager = Minecraft.getMinecraft()
            .getTextureManager();
        int previousFramebuffer = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING),
            previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM),
            previousUnit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_VIEWPORT_BIT
                | GL11.GL_TEXTURE_BIT);
        try {
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDepthMask(false);
            GL11.glColorMask(true, true, true, true);
            GL20.glUseProgram(program);
            GL20.glUniform1f(amountLocation, amount);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
            for (Copy copy : COPIES.values()) {
                if (frame - copy.boundFrame > KEPT_FRAMES) continue;
                ITextureObject texture = manager.getTexture(copy.location);
                if (texture != null) draw(copy, texture.getGlTextureId());
            }
        } finally {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, previousFramebuffer);
            GL20.glUseProgram(previousProgram);
            GL11.glPopAttrib();
            GL13.glActiveTexture(previousUnit);
        }
    }

    /** Draws one copy from its texture, then its mipmaps. */
    private static void draw(Copy copy, int source) {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, source);
        int width = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH),
            height = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (width <= 0 || height <= 0) return;
        if (copy.id == 0 || copy.width != width || copy.height != height) allocate(copy, source, width, height);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, source);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, copy.id, 0);
        if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) return;
        GL11.glViewport(0, 0, width, height);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(-1, -1, 0, 0, 0);
        tessellator.addVertexWithUV(1, -1, 0, 1, 0);
        tessellator.addVertexWithUV(1, 1, 0, 1, 1);
        tessellator.addVertexWithUV(-1, 1, 0, 0, 1);
        tessellator.draw();
        if (copy.levels > 1) {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, copy.id);
            GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        }
        copy.ready = true;
    }

    /** Makes room for a copy the size of its texture, filtered as it is. */
    private static void allocate(Copy copy, int source, int width, int height) {
        int minFilter = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER),
            magFilter = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER),
            wrapS = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S),
            wrapT = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T);
        int levels = 1;
        int maxLevel = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, org.lwjgl.opengl.GL12.GL_TEXTURE_MAX_LEVEL);
        while (levels < MAX_LEVELS && levels <= maxLevel
            && GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, levels, GL11.GL_TEXTURE_WIDTH) > 0) levels++;
        if (copy.id == 0) copy.id = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, copy.id);
        for (int level = 0; level < levels; level++) GL11.glTexImage2D(
            GL11.GL_TEXTURE_2D,
            level,
            GL11.GL_RGBA8,
            Math.max(1, width >> level),
            Math.max(1, height >> level),
            0,
            GL11.GL_RGBA,
            GL11.GL_UNSIGNED_BYTE,
            (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, org.lwjgl.opengl.GL12.GL_TEXTURE_MAX_LEVEL, levels - 1);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, minFilter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, magFilter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, wrapS);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, wrapT);
        copy.width = width;
        copy.height = height;
        copy.levels = levels;
        copy.ready = false;
    }

    /** Whether copies can be drawn: a shader and a framebuffer, made the first time they are needed. */
    private static boolean available() {
        if (initialized) return program != 0;
        initialized = true;
        if (!GLContext.getCapabilities().OpenGL30) return false;
        int vertex = 0, fragment = 0, candidate = 0;
        try {
            vertex = compile(GL20.GL_VERTEX_SHADER, "grey_blend.vert");
            fragment = compile(GL20.GL_FRAGMENT_SHADER, "grey_blend.frag");
            candidate = GL20.glCreateProgram();
            GL20.glAttachShader(candidate, vertex);
            GL20.glAttachShader(candidate, fragment);
            GL20.glLinkProgram(candidate);
            if (GL20.glGetProgrami(candidate, GL20.GL_LINK_STATUS) == GL11.GL_FALSE)
                throw new IOException(GL20.glGetProgramInfoLog(candidate, 4096));
            int previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
            GL20.glUseProgram(candidate);
            GL20.glUniform1i(GL20.glGetUniformLocation(candidate, "source"), 0);
            GL20.glUseProgram(previous);
            amountLocation = GL20.glGetUniformLocation(candidate, "amount");
            framebuffer = GL30.glGenFramebuffers();
            program = candidate;
            candidate = 0;
        } catch (IOException | RuntimeException failure) {
            UralteZauber.LOG.warn("Grey texture copies unavailable; dispel previews only tint colours", failure);
        } finally {
            if (candidate != 0) GL20.glDeleteProgram(candidate);
            if (vertex != 0) GL20.glDeleteShader(vertex);
            if (fragment != 0) GL20.glDeleteShader(fragment);
        }
        return program != 0;
    }

    private static int compile(int type, String file) throws IOException {
        String source;
        try (InputStream input = GreyTextures.class.getResourceAsStream("/assets/uraltezauber/shaders/" + file)) {
            if (input == null) throw new IOException("Missing " + file);
            source = new String(ByteStreams.toByteArray(input), StandardCharsets.UTF_8);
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

    private GreyTextures() {}
}
