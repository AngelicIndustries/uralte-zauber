package org.fentanylsolutions.uraltezauber.common.compat;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.UralteZauberAPI;
import org.fentanylsolutions.uraltezauber.api.ownership.AllianceProvider;
import org.fentanylsolutions.uraltezauber.api.protection.BlockInteractionProvider;
import org.fentanylsolutions.uraltezauber.api.protection.SpellProtectionProvider;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandAccess;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;

import cpw.mods.fml.common.Loader;

public final class CompatManager {

    private static final String SERVER_UTILITIES_MODID = "serverutilities";
    private static final String SERVER_UTILITIES_COMPAT = "org.fentanylsolutions.uraltezauber.compat.serverutilities.ServerUtilitiesCompat";
    private static final String BACKHAND_MODID = "backhand";
    private static final String BACKHAND_COMPAT = "org.fentanylsolutions.uraltezauber.compat.backhand.BackhandPlayerHandAccess";
    private static final String APPLECORE_MODID = "AppleCore";
    private static final String APPLECORE_COMPAT = "org.fentanylsolutions.uraltezauber.compat.applecore.AppleCoreRegenCompat";

    public static void init() {
        if (Loader.isModLoaded(BACKHAND_MODID)) {
            registerBackhand();
        }
        if (Loader.isModLoaded(SERVER_UTILITIES_MODID)) {
            registerServerUtilities();
        }
        if (Loader.isModLoaded(APPLECORE_MODID)) {
            registerAppleCore();
        }
    }

    private static void registerAppleCore() {
        try {
            MinecraftForge.EVENT_BUS.register(
                Class.forName(APPLECORE_COMPAT)
                    .getDeclaredConstructor()
                    .newInstance());
            UralteZauber.LOG.info("Enabled AppleCore regeneration compatibility");
        } catch (ReflectiveOperationException | LinkageError exception) {
            UralteZauber.LOG.warn(
                "AppleCore is present but its regeneration event could not be hooked; mods may still regenerate enfeebled players",
                exception);
        }
    }

    private static void registerBackhand() {
        try {
            PlayerHandAccess compat = (PlayerHandAccess) Class.forName(BACKHAND_COMPAT)
                .getDeclaredConstructor()
                .newInstance();
            PlayerHandCompat.install(compat);
            UralteZauber.LOG.info("Enabled Backhand offhand casting compatibility");
        } catch (ReflectiveOperationException | ClassCastException | LinkageError exception) {
            UralteZauber.LOG.warn(
                "Backhand is present but its hand API is too old for Uralte Zauber compatibility; use Backhand 1.7.0 or newer",
                exception);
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
