package org.fentanylsolutions.uraltezauber.config;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import com.gtnewhorizon.gtnhlib.config.Config;

/** Server-synced acquisition gates. Existing gear remains fully functional, including recharging. */
@Config(modid = UralteZauber.MODID, category = "armour", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class ArmourConfig {

    @Config.Comment("Allow new acquisition of Wizard armour. Individual set toggles also apply. Disabling blocks crafting, upgrade/altar outputs and creative/NEI listings; existing equipment still works and recharges normally.")
    @Config.DefaultBoolean(true)
    public static boolean wizardEnabled = true;

    @Config.Comment("Allow new acquisition of the neutral Wizard set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean wizardNeutral = true;

    @Config.Comment("Allow new acquisition of the fire Wizard set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean wizardFire = true;

    @Config.Comment("Allow new acquisition of the ice Wizard set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean wizardIce = true;

    @Config.Comment("Allow new acquisition of the lightning Wizard set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean wizardLightning = true;

    @Config.Comment("Allow new acquisition of the necromancy Wizard set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean wizardNecromancy = true;

    @Config.Comment("Allow new acquisition of the earth Wizard set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean wizardEarth = true;

    @Config.Comment("Allow new acquisition of the sorcery Wizard set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean wizardSorcery = true;

    @Config.Comment("Allow new acquisition of the healing Wizard set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean wizardHealing = true;

    @Config.Comment("Allow new acquisition of Sage armour. Individual set toggles also apply. Disabling blocks crafting, upgrade/altar outputs and creative/NEI listings; existing equipment still works and recharges normally.")
    @Config.DefaultBoolean(true)
    public static boolean sageEnabled = true;

    @Config.Comment("Allow new acquisition of the neutral Sage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean sageNeutral = true;

    @Config.Comment("Allow new acquisition of the fire Sage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean sageFire = true;

    @Config.Comment("Allow new acquisition of the ice Sage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean sageIce = true;

    @Config.Comment("Allow new acquisition of the lightning Sage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean sageLightning = true;

    @Config.Comment("Allow new acquisition of the necromancy Sage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean sageNecromancy = true;

    @Config.Comment("Allow new acquisition of the earth Sage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean sageEarth = true;

    @Config.Comment("Allow new acquisition of the sorcery Sage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean sageSorcery = true;

    @Config.Comment("Allow new acquisition of the healing Sage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean sageHealing = true;

    @Config.Comment("Allow new acquisition of Battlemage armour. Individual set toggles also apply. Disabling blocks crafting, upgrade/altar outputs and creative/NEI listings; existing equipment still works and recharges normally.")
    @Config.DefaultBoolean(true)
    public static boolean battlemageEnabled = true;

    @Config.Comment("Allow new acquisition of the neutral Battlemage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean battlemageNeutral = true;

    @Config.Comment("Allow new acquisition of the fire Battlemage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean battlemageFire = true;

    @Config.Comment("Allow new acquisition of the ice Battlemage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean battlemageIce = true;

    @Config.Comment("Allow new acquisition of the lightning Battlemage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean battlemageLightning = true;

    @Config.Comment("Allow new acquisition of the necromancy Battlemage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean battlemageNecromancy = true;

    @Config.Comment("Allow new acquisition of the earth Battlemage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean battlemageEarth = true;

    @Config.Comment("Allow new acquisition of the sorcery Battlemage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean battlemageSorcery = true;

    @Config.Comment("Allow new acquisition of the healing Battlemage set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean battlemageHealing = true;

    @Config.Comment("Allow new acquisition of Warlock armour. Individual set toggles also apply. Disabling blocks crafting, upgrade/altar outputs and creative/NEI listings; existing equipment still works and recharges normally.")
    @Config.DefaultBoolean(true)
    public static boolean warlockEnabled = true;

    @Config.Comment("Allow new acquisition of the neutral Warlock set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean warlockNeutral = true;

    @Config.Comment("Allow new acquisition of the fire Warlock set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean warlockFire = true;

    @Config.Comment("Allow new acquisition of the ice Warlock set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean warlockIce = true;

    @Config.Comment("Allow new acquisition of the lightning Warlock set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean warlockLightning = true;

    @Config.Comment("Allow new acquisition of the necromancy Warlock set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean warlockNecromancy = true;

    @Config.Comment("Allow new acquisition of the earth Warlock set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean warlockEarth = true;

    @Config.Comment("Allow new acquisition of the sorcery Warlock set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean warlockSorcery = true;

    @Config.Comment("Allow new acquisition of the healing Warlock set. Existing pieces keep working. Requires the class master toggle.")
    @Config.DefaultBoolean(true)
    public static boolean warlockHealing = true;

    private ArmourConfig() {}
}
