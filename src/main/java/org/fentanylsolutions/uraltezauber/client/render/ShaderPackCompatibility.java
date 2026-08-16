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
            currentShaderPackNameMethod = Class.forName("net.coderbot.iris.Iris")
                .getMethod("getCurrentPackName");
        } catch (ReflectiveOperationException | LinkageError ignored) {
            currentShaderPackNameMethod = null;
        }
        try {
            shadowPassActive = Class.forName("net.coderbot.iris.pipeline.ShadowRenderer")
                .getField("ACTIVE");
        } catch (ReflectiveOperationException | LinkageError ignored) {
            shadowPassActive = null;
        }
    }
}
