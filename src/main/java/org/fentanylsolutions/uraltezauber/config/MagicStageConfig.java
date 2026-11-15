package org.fentanylsolutions.uraltezauber.config;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import com.gtnewhorizon.gtnhlib.config.Config;

/**
 * The magic editor's presets for each stage of a mage, after the spell tiers each can cast. A novice is a new player,
 * whose values are the magic category's starting ones.
 */
@Config(modid = UralteZauber.MODID, category = "magic_stages", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class MagicStageConfig {

    @Config.DefaultDouble(300)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double apprenticeReserve = 300;

    @Config.DefaultDouble(30)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double apprenticeOutflow = 30;

    @Config.DefaultDouble(0.3)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double apprenticeInflow = 0.3;

    @Config.DefaultDouble(800)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double advancedReserve = 800;

    @Config.DefaultDouble(80)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double advancedOutflow = 80;

    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double advancedInflow = 1;

    @Config.DefaultDouble(2000)
    @Config.RangeDouble(min = 1, max = 100000)
    public static double masterReserve = 2000;

    @Config.DefaultDouble(150)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double masterOutflow = 150;

    @Config.DefaultDouble(3)
    @Config.RangeDouble(min = 0.001, max = 100000)
    public static double masterInflow = 3;

    private MagicStageConfig() {}
}
