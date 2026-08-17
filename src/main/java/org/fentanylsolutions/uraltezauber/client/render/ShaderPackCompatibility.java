package org.fentanylsolutions.uraltezauber.client.render;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Optional Angelica/Iris bridge which does not make either mod a classloading dependency. */
@SideOnly(Side.CLIENT)
public final class ShaderPackCompatibility {

    private static boolean lookupComplete;
    private static Object irisApi;
    private static Method isShaderPackInUse;
    private static Method currentShaderPackNameMethod;
    private static Method getPipelineManagerMethod;
    private static Method getPipelineNullableMethod;
    private static Method getPipelinePhaseMethod;
    private static Method setPipelinePhaseMethod;
    private static Object particlePhase;
    private static Field shadowPassActive;

    private ShaderPackCompatibility() {}

    public static boolean isShaderPackActive() {
        if (!lookupComplete) {
            findIrisApi();
        }
        if (irisApi == null || isShaderPackInUse == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(isShaderPackInUse.invoke(irisApi));
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }

    static boolean isCurrentShaderPack(String nameFragment) {
        String packName = currentShaderPackName();
        if (packName == null || nameFragment == null) {
            return false;
        }
        return packName.toLowerCase(Locale.ROOT)
            .contains(nameFragment.toLowerCase(Locale.ROOT));
    }

    public static String currentShaderPackName() {
        if (!isShaderPackActive() || currentShaderPackNameMethod == null) {
            return null;
        }
        try {
            Object packName = currentShaderPackNameMethod.invoke(null);
            return packName instanceof String ? (String) packName : null;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    public static boolean isShadowPass() {
        if (!lookupComplete) {
            findIrisApi();
        }
        if (shadowPassActive == null) {
            return false;
        }
        try {
            return shadowPassActive.getBoolean(null);
        } catch (IllegalAccessException | LinkageError ignored) {
            return false;
        }
    }

    /** Temporarily selects the same shader program family Angelica uses for ordinary world particles. */
    public static PhaseScope enterParticlePhase() {
        if (!isShaderPackActive() || getPipelineManagerMethod == null
            || getPipelineNullableMethod == null
            || getPipelinePhaseMethod == null
            || setPipelinePhaseMethod == null
            || particlePhase == null) {
            return PhaseScope.NO_OP;
        }
        try {
            Object manager = getPipelineManagerMethod.invoke(null);
            Object pipeline = getPipelineNullableMethod.invoke(manager);
            if (pipeline == null) {
                return PhaseScope.NO_OP;
            }
            Object previousPhase = getPipelinePhaseMethod.invoke(pipeline);
            setPipelinePhaseMethod.invoke(pipeline, particlePhase);
            return new PhaseScope(pipeline, previousPhase);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return PhaseScope.NO_OP;
        }
    }

    private static void findIrisApi() {
        lookupComplete = true;
        if (!Loader.isModLoaded("angelica")) {
            return;
        }
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            irisApi = apiClass.getMethod("getInstance")
                .invoke(null);
            isShaderPackInUse = apiClass.getMethod("isShaderPackInUse");
        } catch (ReflectiveOperationException | LinkageError ignored) {
            irisApi = null;
            isShaderPackInUse = null;
        }
        try {
            Class<?> irisClass = Class.forName("net.coderbot.iris.Iris");
            currentShaderPackNameMethod = irisClass.getMethod("getCurrentPackName");
        } catch (ReflectiveOperationException | LinkageError ignored) {
            currentShaderPackNameMethod = null;
        }
        try {
            Class<?> irisClass = Class.forName("net.coderbot.iris.Iris");
            getPipelineManagerMethod = irisClass.getMethod("getPipelineManager");
            Class<?> pipelineManagerClass = Class.forName("net.coderbot.iris.pipeline.PipelineManager");
            Class<?> pipelineClass = Class.forName("net.coderbot.iris.pipeline.WorldRenderingPipeline");
            Class<?> phaseClass = Class.forName("net.coderbot.iris.pipeline.WorldRenderingPhase");
            getPipelineNullableMethod = pipelineManagerClass.getMethod("getPipelineNullable");
            getPipelinePhaseMethod = pipelineClass.getMethod("getPhase");
            setPipelinePhaseMethod = pipelineClass.getMethod("setPhase", phaseClass);
            particlePhase = phaseClass.getField("PARTICLES")
                .get(null);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            getPipelineManagerMethod = null;
            getPipelineNullableMethod = null;
            getPipelinePhaseMethod = null;
            setPipelinePhaseMethod = null;
            particlePhase = null;
        }
        try {
            shadowPassActive = Class.forName("net.coderbot.iris.pipeline.ShadowRenderer")
                .getField("ACTIVE");
        } catch (ReflectiveOperationException | LinkageError ignored) {
            shadowPassActive = null;
        }
    }

    public static final class PhaseScope implements AutoCloseable {

        private static final PhaseScope NO_OP = new PhaseScope(null, null);

        private Object pipeline;
        private final Object previousPhase;

        private PhaseScope(Object pipeline, Object previousPhase) {
            this.pipeline = pipeline;
            this.previousPhase = previousPhase;
        }

        @Override
        public void close() {
            if (pipeline == null || setPipelinePhaseMethod == null || previousPhase == null) {
                return;
            }
            try {
                setPipelinePhaseMethod.invoke(pipeline, previousPhase);
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // The shader pipeline may have been reloaded while rendering this frame.
            } finally {
                pipeline = null;
            }
        }
    }
}
