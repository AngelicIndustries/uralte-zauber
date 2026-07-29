package org.fentanylsolutions.uraltezauber.config;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import com.gtnewhorizon.gtnhlib.config.Config;

@Config(modid = UralteZauber.MODID, category = "client", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
public final class ClientConfig {

    @Config.Comment("Show the selected spell and cooldown HUD while holding a wand.")
    @Config.DefaultBoolean(true)
    public static boolean showWandHud = true;

    private ClientConfig() {}
}
