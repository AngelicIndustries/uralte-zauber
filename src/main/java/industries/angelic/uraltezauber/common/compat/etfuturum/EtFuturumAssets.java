package industries.angelic.uraltezauber.common.compat.etfuturum;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.Side;
import industries.angelic.uraltezauber.UralteZauber;

/** Resource names supplied by the pinned GTNH Et Futurum Requiem build. */
public final class EtFuturumAssets {

    public static final String LECTERN_VERSION = "1.14.4";

    public static final String MOD_ID = "etfuturum";
    public static final String ENDER_EYE_DEATH = "entity.ender_eye.death";
    public static final String ILLUSIONER_PREPARE_BLINDNESS = "entity.illusioner.prepare_blindness";
    public static final String EVOKER_PREPARE_ATTACK = "entity.evoker.prepare_attack";
    public static final String ELDER_GUARDIAN_CURSE = "entity.elder_guardian.curse";
    public static final String ELYTRA_FLYING = "item.elytra.flying";
    public static final String GUARDIAN_ATTACK = "entity.guardian.attack";
    public static final String EVOKER_CAST_SPELL = "entity.evoker.cast_spell";
    public static final String ILLUSIONER_PREPARE_MIRROR = "entity.illusioner.prepare_mirror";
    public static final String ELDER_GUARDIAN_DEATH = "entity.elder_guardian.death";
    public static final String FURNACE_FIRE_CRACKLE = "block.furnace.fire_crackle";
    public static final String ELDER_GUARDIAN_AMBIENT = "entity.elder_guardian.ambient";
    public static final String SHULKER_SHOOT = "entity.shulker.shoot";
    public static final String EVOKER_PREPARE_SUMMON = "entity.evoker.prepare_summon";
    public static final String EVOKER_PREPARE_WOLOLO = "entity.evoker.prepare_wololo";
    public static final String ENDER_CHEST_OPEN = "block.ender_chest.open";
    public static final String FIREWORK_ROCKET_BLAST = "entity.firework_rocket.blast";

    public static final ResourceLocation HUSK_TEXTURE = new ResourceLocation("textures/entity/zombie/husk.png");
    public static final ResourceLocation STRAY_TEXTURE = new ResourceLocation("textures/entity/skeleton/stray.png");
    public static final ResourceLocation STRAY_OVERLAY = new ResourceLocation(
        "textures/entity/skeleton/stray_overlay.png");

    private static final String SOUND_NAMESPACE = "minecraft_1.21.10:";
    private static final String ASSET_DIRECTOR_COMPAT_CLASS = UralteZauber.MODGROUP + "."
        + UralteZauber.MODID
        + ".common.compat.etfuturum.EtFuturumAssetDirectorCompat";

    private static final String[] SPELL_SOUND_EVENTS = { "entity.vex.ambient", "entity.vex.hurt", "entity.vex.death",
        "entity.vex.charge", "entity.evoker_fangs.attack", ENDER_EYE_DEATH, ILLUSIONER_PREPARE_BLINDNESS,
        EVOKER_PREPARE_ATTACK, ELDER_GUARDIAN_CURSE, ELYTRA_FLYING, GUARDIAN_ATTACK, EVOKER_CAST_SPELL,
        ILLUSIONER_PREPARE_MIRROR, ELDER_GUARDIAN_DEATH, FURNACE_FIRE_CRACKLE, ELDER_GUARDIAN_AMBIENT, SHULKER_SHOOT,
        EVOKER_PREPARE_SUMMON, EVOKER_PREPARE_WOLOLO, ENDER_CHEST_OPEN, FIREWORK_ROCKET_BLAST };

    /** Registers the lectern model and modern sound events early enough for AssetDirector's pre-init fetch. */
    public static void registerAssets() {
        if (FMLLaunchHandler.side() != Side.CLIENT || !Loader.isModLoaded(MOD_ID)) {
            return;
        }
        try {
            Class<?> compatClass = Class.forName(ASSET_DIRECTOR_COMPAT_CLASS);
            Method register = compatClass.getMethod("registerAssets");
            register.invoke(null);
            UralteZauber.LOG
                .info("Registered lectern assets and {} Et Futurum spell sound events", SPELL_SOUND_EVENTS.length);
        } catch (ClassNotFoundException | NoSuchMethodException | IllegalAccessException exception) {
            UralteZauber.LOG.error("Unable to register Et Futurum assets with AssetDirector", exception);
        } catch (InvocationTargetException exception) {
            UralteZauber.LOG.error("Unable to register Et Futurum assets with AssetDirector", exception.getCause());
        } catch (LinkageError error) {
            UralteZauber.LOG.error("Unable to link Et Futurum's AssetDirector API", error);
        }
    }

    static String[] spellSoundEvents() {
        return SPELL_SOUND_EVENTS.clone();
    }

    public static String sound(String path) {
        return SOUND_NAMESPACE + path;
    }

    /**
     * Uses a sound event supplied by Et Futurum's AssetDirector-backed modern
     * Minecraft namespace, while retaining a self-contained fallback when the
     * optional mod is absent.
     */
    public static String soundOrFallback(String path, String fallback) {
        return selectSound(Loader.isModLoaded(MOD_ID), path, fallback);
    }

    static String selectSound(boolean etFuturumLoaded, String path, String fallback) {
        if (path == null || path.isEmpty()) {
            throw new IllegalArgumentException("Modern sound path must not be empty");
        }
        if (fallback == null || fallback.isEmpty()) {
            throw new IllegalArgumentException("Fallback sound must not be empty");
        }
        return etFuturumLoaded ? sound(path) : fallback;
    }

    private EtFuturumAssets() {}
}
