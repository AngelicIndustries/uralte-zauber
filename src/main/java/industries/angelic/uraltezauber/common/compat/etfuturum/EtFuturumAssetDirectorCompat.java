package industries.angelic.uraltezauber.common.compat.etfuturum;

import makamys.mclib.ext.assetdirector.ADConfig;
import makamys.mclib.ext.assetdirector.AssetDirectorAPI;

/** Direct optional integration isolated so it is never linked without Et Futurum. */
public final class EtFuturumAssetDirectorCompat {

    private static final String ASSET_VERSION = "1.21.10";
    private static final String SPELL_SOUND_CATEGORY = "player";

    public static void registerAssets() {
        ADConfig config = new ADConfig();
        // Block models and textures live in the client jar, outside the sound asset index.
        config.addJar(EtFuturumAssets.LECTERN_VERSION);
        for (String soundEvent : EtFuturumAssets.spellSoundEvents()) {
            config.addSoundEvent(ASSET_VERSION, soundEvent, category(soundEvent));
        }
        AssetDirectorAPI.register(config);
    }

    /**
     * Et Futurum requests these events too, in their vanilla categories. AssetDirector keeps the first category it is
     * given for an event and warns about the rest, so ask for the same one.
     */
    static String category(String soundEvent) {
        return switch (soundEvent) {
            case EtFuturumAssets.FURNACE_FIRE_CRACKLE, EtFuturumAssets.ENDER_CHEST_OPEN -> "block";
            case EtFuturumAssets.SHULKER_SHOOT -> "hostile";
            case EtFuturumAssets.ENDER_EYE_DEATH -> "neutral";
            default -> SPELL_SOUND_CATEGORY;
        };
    }

    private EtFuturumAssetDirectorCompat() {}
}
