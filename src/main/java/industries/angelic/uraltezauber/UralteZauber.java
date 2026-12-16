package industries.angelic.uraltezauber;

import net.minecraft.server.MinecraftServer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLConstructionEvent;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import industries.angelic.uraltezauber.config.DebugConfig;
import industries.angelic.uraltezauber.gametest.GameTestRunner;
import industries.angelic.uraltezauber.gametest.GameTests;

@Mod(
    modid = UralteZauber.MODID,
    version = Tags.VERSION,
    name = UralteZauber.MODNAME,
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:Baubles|Expanded@[2.2.21-GTNH,);"
        + "required-after:modularui2@[2.3.80-1.7.10,);required-after:chunkapi@[0.8.4,);"
        + "required-after:gtnhlib@[0.11.30,);"
        + "required-after:angellib@[1.0.0,);"
        + "after:Waila;after:TwilightForest;after:etfuturum;after:backhand@[1.7.0,);after:dimdoors",
    guiFactory = UralteZauber.MODGROUP + "." + UralteZauber.MODID + ".client.gui.GuiFactory",
    customProperties = { @Mod.CustomProperty(k = "license", v = "GPL-3.0-only"),
        @Mod.CustomProperty(k = "issueTrackerUrl", v = "https://github.com/AngelicIndustries/uralte-zauber/issues") })
public class UralteZauber {

    public static final String MODID = "uraltezauber";
    public static final String MODNAME = "Uralte Zauber";
    public static final String MODGROUP = "industries.angelic";
    public static final Logger LOG = LogManager.getLogger(MODID);
    /** {@code -Duraltezauber.gametest=<all|name|prefix>} runs those game tests headless and exits with the result. */
    public static final String GAME_TEST_PROPERTY = "uraltezauber.gametest";

    @Mod.Instance(MODID)
    public static UralteZauber instance;

    private static boolean environmentDebugMode;

    @SidedProxy(
        clientSide = MODGROUP + "." + MODID + ".ClientProxy",
        serverSide = MODGROUP + "." + MODID + ".CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void construction(FMLConstructionEvent event) {
        EtFuturumAssets.registerAssets();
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

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        String pattern = System.getProperty(GAME_TEST_PROPERTY);
        if (pattern != null) {
            GameTestRunner.start(GameTests.matching(pattern), MinecraftServer.getServer(), true);
        }
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        industries.angelic.uraltezauber.common.magic.SustainedCasts.clear();
        int code = GameTestRunner.headlessExitCode();
        // A headless run that stops before it reports has crashed the server: fail it, not the build's luck
        if (code < 0 && System.getProperty(GAME_TEST_PROPERTY) != null) code = 1;
        if (code >= 0) {
            // FML refuses a mod's System.exit; this is its sanctioned way out.
            FMLCommonHandler.instance()
                .exitJava(code, false);
        }
    }

    /** Game tests rebuild an arena near spawn, so they are only offered in debug mode or a headless test run. */
    public static boolean areGameTestsEnabled() {
        return isDebugMode() || System.getProperty(GAME_TEST_PROPERTY) != null;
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
