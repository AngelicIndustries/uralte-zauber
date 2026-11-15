package org.fentanylsolutions.uraltezauber.config;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import com.gtnewhorizon.gtnhlib.config.Config;

/** Fireball as a channelled spell: what each step of power and reach costs, and how it misfires. */
@Config(modid = UralteZauber.MODID, category = "magic_fireball", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class FireballConfig {

    @Config.Comment({
        "Mana the weakest Fireball needs in its one tick. It sets the spell's tier: a novice wand lets 12",
        "through, an apprentice wand 40." })
    @Config.DefaultDouble(16)
    @Config.RangeDouble(min = 0.01, max = 100000)
    public static double weakestMana = 16;

    @Config.Comment("Damage of the weakest Fireball. Each step of power adds a point.")
    @Config.DefaultDouble(5)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double baseDamage = 5;

    @Config.Comment({ "Damage gained each time the mana poured into power is multiplied by e (about 2.7):",
        "damage = baseDamage + this × ln(mana / weakestMana). Higher grows faster; there is no cap." })
    @Config.DefaultDouble(10)
    @Config.RangeDouble(min = 0.01, max = 1000)
    public static double damagePerEFold = 10;

    @Config.Comment("Highest damage power can be tuned to.")
    @Config.DefaultDouble(50)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double maxDamage = 50;

    @Config.Comment("Range of the weakest Fireball, in blocks.")
    @Config.DefaultDouble(20)
    @Config.RangeDouble(min = 1, max = 1000)
    public static double baseRange = 20;

    @Config.Comment("Blocks of range each step of reach adds.")
    @Config.DefaultDouble(10)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double rangePerStep = 10;

    @Config.Comment("Steps of reach above the weakest Fireball's.")
    @Config.DefaultInt(4)
    @Config.RangeInt(min = 0, max = 50)
    public static int reachSteps = 4;

    @Config.Comment("Mana each step of reach costs.")
    @Config.DefaultDouble(2)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double manaPerReachStep = 2;

    @Config.Comment("Base chance a Fireball misfires, before strain, mental health and affinity.")
    @Config.DefaultDouble(0.02)
    @Config.RangeDouble(min = 0, max = 1)
    public static double instability = 0.02;

    @Config.Comment("Relative odds that a misfire fizzles: the mana is spent and nothing is cast.")
    @Config.DefaultDouble(0.4)
    @Config.RangeDouble(min = 0, max = 100)
    public static double fizzleWeight = 0.4;

    @Config.Comment("Relative odds that a misfire backfires, burning its caster.")
    @Config.DefaultDouble(0.3)
    @Config.RangeDouble(min = 0, max = 100)
    public static double backfireWeight = 0.3;

    @Config.Comment("Relative odds that a misfire surges: the Fireball flies, but strains its caster harder.")
    @Config.DefaultDouble(0.3)
    @Config.RangeDouble(min = 0, max = 100)
    public static double surgeWeight = 0.3;

    @Config.Comment("Share of the Fireball's damage a backfire deals its caster.")
    @Config.DefaultDouble(0.3)
    @Config.RangeDouble(min = 0, max = 10)
    public static double backfireDamageShare = 0.3;

    @Config.Comment("Seconds a backfire sets its caster on fire for.")
    @Config.DefaultInt(3)
    @Config.RangeInt(min = 0, max = 60)
    public static int backfireFireSeconds = 3;

    private FireballConfig() {}
}
