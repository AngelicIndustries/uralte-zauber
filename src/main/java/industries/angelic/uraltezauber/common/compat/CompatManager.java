package industries.angelic.uraltezauber.common.compat;

import net.minecraft.block.Block;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.Loader;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.UralteZauberAPI;
import industries.angelic.uraltezauber.api.ownership.AllianceProvider;
import industries.angelic.uraltezauber.api.protection.BlockInteractionProvider;
import industries.angelic.uraltezauber.api.protection.SpellProtectionProvider;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandAccess;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;

public final class CompatManager {

    private static final String SERVER_UTILITIES_MODID = "serverutilities";
    private static final String SERVER_UTILITIES_COMPAT = "industries.angelic.uraltezauber.compat.serverutilities.ServerUtilitiesCompat";
    private static final String BACKHAND_MODID = "backhand";
    private static final String BACKHAND_COMPAT = "industries.angelic.uraltezauber.compat.backhand.BackhandPlayerHandAccess";
    private static final String APPLECORE_MODID = "AppleCore";
    private static final String APPLECORE_COMPAT = "industries.angelic.uraltezauber.compat.applecore.AppleCoreRegenCompat";
    private static final String DIMDOORS_MODID = "dimdoors";
    private static final String DIMDOORS_COMPAT = "industries.angelic.uraltezauber.compat.dimdoors.DimDoorsLimboCompat";
    private static final String DIMDOORS_CONTENT = "industries.angelic.uraltezauber.compat.dimdoors.DimDoorsContent";
    private static final String OPENBLOCKS_MODID = "OpenBlocks";
    private static final String OPENBLOCKS_COMPAT = "industries.angelic.uraltezauber.compat.openblocks.OpenBlocksGraveCompat";
    private static final String PROJECT_ZULU_MODID = "ProjectZulu|Core";
    private static final String PROJECT_ZULU_COMPAT = "industries.angelic.uraltezauber.compat.projectzulu.ProjectZuluPossessionCompat";

    /** Content that must exist before blocks and spell behaviors are frozen, which is too late for {@link #init}. */
    public static void preInit() {
        if (Loader.isModLoaded(DIMDOORS_MODID)) {
            registerDimDoorsContent();
        }
    }

    private static void registerDimDoorsContent() {
        try {
            Class.forName(DIMDOORS_CONTENT)
                .getMethod("register")
                .invoke(null);
            UralteZauber.LOG.info("Registered the Spectral Warp Door for Dimensional Doors");
        } catch (ReflectiveOperationException | LinkageError exception) {
            UralteZauber.LOG
                .warn("Dimensional Doors is present without the door API; Spectral Warp Door can't be cast", exception);
        }
    }

    public static void init() {
        cpw.mods.fml.common.event.FMLInterModComms.sendMessage(
            "Waila",
            "register",
            "industries.angelic.uraltezauber.compat.waila.ManaSourceProvider.register");
        if (Loader.isModLoaded("supernova")) registerLightColour();
        if (Loader.isModLoaded(BACKHAND_MODID)) {
            registerBackhand();
        }
        if (Loader.isModLoaded(SERVER_UTILITIES_MODID)) {
            registerServerUtilities();
        }
        if (Loader.isModLoaded(APPLECORE_MODID)) {
            registerAppleCore();
        }
        if (Loader.isModLoaded(DIMDOORS_MODID)) {
            registerDimDoors();
        }
        if (Loader.isModLoaded(OPENBLOCKS_MODID)) {
            registerOpenBlocks();
        }
        if (Loader.isModLoaded(PROJECT_ZULU_MODID)) {
            registerProjectZulu();
        }
    }

    private static void registerProjectZulu() {
        try {
            MinecraftForge.EVENT_BUS.register(
                Class.forName(PROJECT_ZULU_COMPAT)
                    .getDeclaredConstructor()
                    .newInstance());
            UralteZauber.LOG.info("Enabled Project Zulu compatibility for possessed creatures");
        } catch (ReflectiveOperationException | LinkageError exception) {
            UralteZauber.LOG.warn(
                "Project Zulu is present but its animals differ; they won't fight back against possessed creatures",
                exception);
        }
    }

    private static void registerOpenBlocks() {
        try {
            Object compat = Class.forName(OPENBLOCKS_COMPAT)
                .getDeclaredConstructor()
                .newInstance();
            MinecraftForge.EVENT_BUS.register(compat);
            industries.angelic.uraltezauber.common.spell.Resurrection
                .installGraveKeeper((industries.angelic.uraltezauber.common.spell.Resurrection.GraveKeeper) compat);
            UralteZauber.LOG.info("Enabled OpenBlocks grave compatibility");
        } catch (ReflectiveOperationException | ClassCastException | LinkageError exception) {
            UralteZauber.LOG.warn(
                "OpenBlocks is present but its grave API differs; revived players won't get their grave back",
                exception);
        }
    }

    private static void registerDimDoors() {
        try {
            MinecraftForge.EVENT_BUS.register(
                Class.forName(DIMDOORS_COMPAT)
                    .getDeclaredConstructor()
                    .newInstance());
            UralteZauber.LOG.info("Enabled Dimensional Doors Limbo compatibility");
        } catch (ReflectiveOperationException | LinkageError exception) {
            UralteZauber.LOG.warn(
                "Dimensional Doors is present without LimboDeathEvent; the Amulet of the Immortal cannot save players from Limbo",
                exception);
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

    /** A warm white for Light. Supernova reads the player's colour overrides afterwards, in postInit. */
    private static void registerLightColour() {
        try {
            Class.forName("com.mitchej123.supernova.api.LightColorRegistry")
                .getMethod("register", Block.class, int.class, int.class, int.class)
                .invoke(null, ModBlocks.MAGIC_LIGHT, 15, 14, 14);
        } catch (ReflectiveOperationException | LinkageError exception) {
            UralteZauber.LOG.warn("Could not set the Light spell's colour in Supernova", exception);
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
