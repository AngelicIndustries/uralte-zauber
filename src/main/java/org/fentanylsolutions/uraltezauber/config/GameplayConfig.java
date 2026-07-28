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

    @Config.Comment("Allow spells to damage their caster and entities considered allied to their caster.")
    @Config.DefaultBoolean(false)
    public static boolean allowFriendlyFire = false;

    @Config.Comment("Treat ServerUtilities team members and allies as spell allies when ServerUtilities is installed.")
    @Config.DefaultBoolean(true)
    public static boolean respectServerUtilitiesTeams = true;

    @Config.Comment("Respect ServerUtilities PvP, safe-spawn, and claim permissions when ServerUtilities is installed.")
    @Config.DefaultBoolean(true)
    public static boolean respectServerUtilitiesClaims = true;

    @Config.Comment("Maximum mana stored by a novice wand.")
    @Config.DefaultInt(700)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int noviceWandManaCapacity = 700;

    @Config.Comment("Number of spell slots on a wand before attunement upgrades.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 1, max = 16)
    public static int baseWandSpellSlots = 5;

    @Config.Comment("Mana restored by each magic crystal consumed in an Arcane Workbench.")
    @Config.DefaultInt(100)
    @Config.RangeInt(min = 1, max = 1_000_000)
    public static int manaPerMagicCrystal = 100;

    private GameplayConfig() {}
}
