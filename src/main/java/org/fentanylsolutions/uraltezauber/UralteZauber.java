package org.fentanylsolutions.uraltezauber;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.fentanylsolutions.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import org.fentanylsolutions.uraltezauber.config.DebugConfig;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLConstructionEvent;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;

@Mod(
    modid = UralteZauber.MODID,
    version = Tags.VERSION,
    name = UralteZauber.MODNAME,
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:Baubles|Expanded@[2.2.21-GTNH,);"
        + "required-after:modularui2@[2.3.80-1.7.10,);required-after:chunkapi@[0.8.4,);"
        + "required-after:gtnhlib@[0.11.30,);"
        + "required-after:fentlib@[0.0.53,);"
        + "after:Waila;after:TwilightForest;after:etfuturum;after:backhand@[1.7.0,)",
    guiFactory = UralteZauber.MODGROUP + "." + UralteZauber.MODID + ".client.gui.GuiFactory",
    customProperties = { @Mod.CustomProperty(k = "license", v = "GPL-3.0-only"),
        @Mod.CustomProperty(k = "issueTrackerUrl", v = "https://github.com/JackOfNoneTrades/uralte-zauber/issues"),
        @Mod.CustomProperty(k = "backgroundFile", v = "assets/uraltezauber/background.png") })
public class UralteZauber {

    public static final String MODID = "uraltezauber";
    public static final String MODNAME = "Uralte Zauber";
    public static final String MODGROUP = "org.fentanylsolutions";
    public static final Logger LOG = LogManager.getLogger(MODID);

    private static boolean environmentDebugMode;

    @SidedProxy(
        clientSide = MODGROUP + "." + MODID + ".ClientProxy",
        serverSide = MODGROUP + "." + MODID + ".CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void construction(FMLConstructionEvent event) {
        EtFuturumAssets.registerSoundAssets();
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        failIfOriginalWizardryIsLoaded();
        environmentDebugMode = System.getenv("MCMODDING_DEBUG_MODE") != null;
        LOG.info("MCMODDING_DEBUG_MODE env var: {}", environmentDebugMode);
        proxy.preInit(event);
        LOG.info("debugMode config option: {}", DebugConfig.debugMode);
        LOG.info("isDebugMode: {}", isDebugMode());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        proxy.serverStarting(event);
    }

    public static boolean isDebugMode() {
        return environmentDebugMode || DebugConfig.debugMode;
    }

    public static void debug(String message, Object... parameters) {
        if (isDebugMode()) {
            LOG.info("DEBUG: " + message, parameters);
        }
    }

    private static void failIfOriginalWizardryIsLoaded() {
        if (Loader.isModLoaded("wizardry")) {
            String message = "Uralte Zauber replaces Electroblob's Wizardry; remove the original 'wizardry' mod.";
            FMLCommonHandler.instance()
                .raiseException(new IllegalStateException(message), message, true);
        }
    }
}
