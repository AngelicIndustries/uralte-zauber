package industries.angelic.uraltezauber.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.uraltezauber.UralteZauber;

@Config(modid = UralteZauber.MODID, category = "debug", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
public final class DebugConfig {

    @Config.Comment("Enable debug mode.")
    @Config.DefaultBoolean(false)
    public static boolean debugMode = false;

    private DebugConfig() {}
}
