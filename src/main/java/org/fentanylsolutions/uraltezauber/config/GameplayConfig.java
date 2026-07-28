package org.fentanylsolutions.uraltezauber.config;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import com.gtnewhorizon.gtnhlib.config.Config;

@Config(modid = UralteZauber.MODID, category = "gameplay", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class GameplayConfig {

    @Config.Comment("Require players to discover a spell before its name and details are revealed.")
    @Config.DefaultBoolean(true)
    public static boolean enableSpellDiscovery = true;

    private GameplayConfig() {}
}
