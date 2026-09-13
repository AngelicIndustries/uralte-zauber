package org.fentanylsolutions.uraltezauber.client.render;

import java.lang.reflect.Method;
import java.nio.FloatBuffer;

import net.minecraft.block.Block;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL20;

/** Optional, cached Angelica bridge: detached terrain should not receive a mob's reflection material. */
final class HeldBlockShaderScope implements AutoCloseable {

    private static final HeldBlockShaderScope NO_OP = new HeldBlockShaderScope(null, 0, 0);
    private static final FloatBuffer ATTRIBUTE = BufferUtils.createFloatBuffer(4);
    private static boolean lookedUp;
    private static boolean warned;
    private static Method getOverride, setOverride, setMaterial;
    private static Object terrainPhase;
    private static int materialAttribute;

    private final Object previousPhase;
    private final float previousMaterial, previousRenderType;

    private HeldBlockShaderScope(Object previousPhase, float previousMaterial, float previousRenderType) {
        this.previousPhase = previousPhase;
        this.previousMaterial = previousMaterial;
        this.previousRenderType = previousRenderType;
    }

    static HeldBlockShaderScope enter(Block block, int metadata) {
        if (!ShaderPackCompatibility.isShaderPackActive()) return NO_OP;
        if (!lookedUp) {
            lookedUp = true;
            try {
                Class<?> programs = Class.forName("net.coderbot.iris.layer.GbufferPrograms");
                Class<?> phase = Class.forName("net.coderbot.iris.pipeline.WorldRenderingPhase");
                getOverride = programs.getMethod("getOverridePhase");
                setOverride = programs.getMethod("setOverridePhase", phase);
                terrainPhase = phase.getField("TERRAIN_SOLID")
                    .get(null);
                setMaterial = Class.forName("com.gtnewhorizons.angelica.rendering.FallingBlockRendering")
                    .getMethod("setEntityAttribute", Block.class, int.class);
                materialAttribute = Class.forName("net.coderbot.iris.gl.shader.ProgramCreator")
                    .getField("MC_ENTITY")
                    .getInt(null);
            } catch (ReflectiveOperationException | LinkageError e) {
                setMaterial = null;
                warn(e);
            }
        }
        if (setMaterial == null) return NO_OP;
        HeldBlockShaderScope scope = null;
        try {
            ATTRIBUTE.clear();
            GL20.glGetVertexAttrib(materialAttribute, GL20.GL_CURRENT_VERTEX_ATTRIB, ATTRIBUTE);
            scope = new HeldBlockShaderScope(getOverride.invoke(null), ATTRIBUTE.get(0), ATTRIBUTE.get(1));
            // Matches Angelica's falling-block renderer, but restores the actual previous state for nested draws.
            setOverride.invoke(null, terrainPhase);
            setMaterial.invoke(null, block, metadata);
            return scope;
        } catch (ReflectiveOperationException | LinkageError e) {
            if (scope != null) scope.close();
            warn(e);
            return NO_OP;
        }
    }

    @Override
    public void close() {
        if (this == NO_OP) return;
        try {
            GL20.glVertexAttrib2f(materialAttribute, previousMaterial, previousRenderType);
            setOverride.invoke(null, previousPhase);
        } catch (ReflectiveOperationException | LinkageError e) {
            warn(e);
        }
    }

    private static void warn(Throwable error) {
        if (warned) return;
        warned = true;
        UralteZauber.LOG
            .warn("Held-block terrain shader integration unavailable; using ordinary entity rendering", error);
    }
}
