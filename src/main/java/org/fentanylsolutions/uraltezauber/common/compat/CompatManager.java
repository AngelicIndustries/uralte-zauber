package org.fentanylsolutions.uraltezauber.common.compat;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.UralteZauberAPI;
import org.fentanylsolutions.uraltezauber.api.ownership.AllianceProvider;
import org.fentanylsolutions.uraltezauber.api.protection.BlockInteractionProvider;
import org.fentanylsolutions.uraltezauber.api.protection.SpellProtectionProvider;

import cpw.mods.fml.common.Loader;

public final class CompatManager {

    private static final String SERVER_UTILITIES_MODID = "serverutilities";
    private static final String SERVER_UTILITIES_COMPAT = "org.fentanylsolutions.uraltezauber.compat.serverutilities.ServerUtilitiesCompat";

    public static void init() {
        if (Loader.isModLoaded(SERVER_UTILITIES_MODID)) {
            registerServerUtilities();
        }
    }

    private static void registerServerUtilities() {
        try {
            Object compat = Class.forName(SERVER_UTILITIES_COMPAT)
                .getDeclaredConstructor()
                .newInstance();
            ResourceLocation id = new ResourceLocation(UralteZauber.MODID, SERVER_UTILITIES_MODID);
            UralteZauberAPI.registerAllianceProvider(id, (AllianceProvider) compat);
            UralteZauberAPI.registerProtectionProvider(id, (SpellProtectionProvider) compat);
            UralteZauberAPI.registerBlockInteractionProvider(id, (BlockInteractionProvider) compat);
            UralteZauber.LOG.info("Enabled ServerUtilities team, claim, and block interaction compatibility");
        } catch (ReflectiveOperationException | ClassCastException exception) {
            throw new IllegalStateException("Unable to initialize ServerUtilities compatibility", exception);
        }
    }

    private CompatManager() {}
}
