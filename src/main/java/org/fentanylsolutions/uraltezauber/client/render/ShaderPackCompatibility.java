package org.fentanylsolutions.uraltezauber.client.render;

import java.lang.reflect.Method;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Optional Angelica/Iris bridge which does not make either mod a classloading dependency. */
@SideOnly(Side.CLIENT)
final class ShaderPackCompatibility {

    private static boolean lookupComplete;
    private static Object irisApi;
    private static Method isShaderPackInUse;

    private ShaderPackCompatibility() {}

    static boolean isShaderPackActive() {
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
    }
}
