package industries.angelic.uraltezauber.client.render;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

import com.google.common.io.ByteStreams;

import industries.angelic.uraltezauber.UralteZauber;

/** A cached, optional GL2 material. No per-frame compilation, file IO, or shader-pack assumptions. */
final class SpellSurfaceProgram {

    private final String name;
    private final String vertexFile;
    private final java.util.Map<String, Integer> uniforms = new java.util.HashMap<>();
    private boolean initialized, sceneInitialized;
    private int program, timeLocation, fadeLocation;

    SpellSurfaceProgram(String name) {
        this(name, "spell_billboard.vert");
    }

    SpellSurfaceProgram(String name, String vertexFile) {
        this.name = name;
        this.vertexFile = vertexFile;
    }

    void uniform(String name, float value) {
        GL20.glUniform1f(uniforms.computeIfAbsent(name, key -> GL20.glGetUniformLocation(program, key)), value);
    }

    void colour(String name, float[] rgb) {
        GL20.glUniform3f(
            uniforms.computeIfAbsent(name, key -> GL20.glGetUniformLocation(program, key)),
            rgb[0],
            rgb[1],
            rgb[2]);
    }

    /** Capture after binding the shader. Do not distort foreground geometry if depth is unavailable. */
    boolean bindScene() {
        if (!sceneInitialized) {
            SceneCapture.samplers(program);
            sceneInitialized = true;
        }
        return SceneCapture.bind(
            uniforms.computeIfAbsent("viewport", key -> GL20.glGetUniformLocation(program, key)),
            uniforms.computeIfAbsent("useDepth", key -> GL20.glGetUniformLocation(program, key)),
            true);
    }

    void releaseScene() {
        SceneCapture.release();
    }

    boolean available() {
        initialize();
        return program != 0;
    }

    void bind(float time, float fade) {
        GL20.glUseProgram(program);
        GL20.glUniform1f(timeLocation, time);
        GL20.glUniform1f(fadeLocation, fade);
    }

    private void initialize() {
        if (initialized) return;
        initialized = true;
        if (!GLContext.getCapabilities().OpenGL20) return;
        int vertex = 0, fragment = 0, candidate = 0;
        try {
            vertex = compile(GL20.GL_VERTEX_SHADER, vertexFile);
            fragment = compile(GL20.GL_FRAGMENT_SHADER, name + ".frag");
            candidate = GL20.glCreateProgram();
            GL20.glAttachShader(candidate, vertex);
            GL20.glAttachShader(candidate, fragment);
            GL20.glLinkProgram(candidate);
            if (GL20.glGetProgrami(candidate, GL20.GL_LINK_STATUS) == GL11.GL_FALSE)
                throw new IOException(GL20.glGetProgramInfoLog(candidate, 4096));
            timeLocation = GL20.glGetUniformLocation(candidate, "time");
            fadeLocation = GL20.glGetUniformLocation(candidate, "fade");
            program = candidate;
            candidate = 0;
        } catch (IOException | RuntimeException failure) {
            UralteZauber.LOG.warn("Spell surface {} unavailable; using fixed-function fallback", name, failure);
        } finally {
            if (candidate != 0) GL20.glDeleteProgram(candidate);
            if (vertex != 0) GL20.glDeleteShader(vertex);
            if (fragment != 0) GL20.glDeleteShader(fragment);
        }
    }

    private static int compile(int type, String file) throws IOException {
        String source;
        try (
            InputStream input = SpellSurfaceProgram.class.getResourceAsStream("/assets/uraltezauber/shaders/" + file)) {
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
}
