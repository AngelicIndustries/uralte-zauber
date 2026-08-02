package org.fentanylsolutions.uraltezauber.common.compat.etfuturum;

import makamys.mclib.ext.assetdirector.ADConfig;
import makamys.mclib.ext.assetdirector.AssetDirectorAPI;

/** Direct optional integration isolated so it is never linked without Et Futurum. */
public final class EtFuturumAssetDirectorCompat {

    private static final String ASSET_VERSION = "1.21.10";
    private static final String SPELL_SOUND_CATEGORY = "player";

    public static void registerSpellSounds() {
        ADConfig config = new ADConfig();
        for (String soundEvent : EtFuturumAssets.spellSoundEvents()) {
            config.addSoundEvent(ASSET_VERSION, soundEvent, SPELL_SOUND_CATEGORY);
        }
        AssetDirectorAPI.register(config);
    }

    private EtFuturumAssetDirectorCompat() {}
}
