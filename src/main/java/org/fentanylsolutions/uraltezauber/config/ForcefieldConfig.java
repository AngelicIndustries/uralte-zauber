package org.fentanylsolutions.uraltezauber.config;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import com.gtnewhorizon.gtnhlib.config.Config;

/** Forcefield as a channelled spell: raising and keeping it, what blows cost it, and how it misfires. */
@Config(modid = UralteZauber.MODID, category = "magic_forcefield", configSubDirectory = UralteZauber.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class ForcefieldConfig {

    @Config.Comment({ "Mana raising a field costs in its one tick, before its radius. With raiseManaPerRadius it sets",
        "the spell's tier: an apprentice wand lets 40 through." })
    @Config.DefaultDouble(25)
    @Config.RangeDouble(min = 0, max = 100000)
    public static double raiseMana = 25;

    @Config.Comment("Mana raising a field costs for each block of its radius.")
    @Config.DefaultDouble(10)
    @Config.RangeDouble(min = 0, max = 100000)
    public static double raiseManaPerRadius = 10;

    @Config.Comment("Mana a field costs each second it stands, per block of its radius squared.")
    @Config.DefaultDouble(0.5)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double upkeepPerRadiusSquared = 0.5;

    @Config.Comment("Smallest radius a field can be tuned to, in blocks.")
    @Config.DefaultInt(2)
    @Config.RangeInt(min = 1, max = 32)
    public static int minRadius = 2;

    @Config.Comment("Largest radius a field can be tuned to, in blocks.")
    @Config.DefaultInt(6)
    @Config.RangeInt(min = 1, max = 32)
    public static int maxRadius = 6;

    @Config.Comment({ "Radius of an untuned field, in blocks. Blows cost a field radius / this times their mana: a",
        "wider field is thinner." })
    @Config.DefaultInt(3)
    @Config.RangeInt(min = 1, max = 32)
    public static int defaultRadius = 3;

    @Config.Comment("Mana a field of the default radius pays to stop a blow, per point of its damage.")
    @Config.DefaultDouble(3)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double manaPerDamage = 3;

    @Config.Comment({ "Mana a field of the default radius pays to stop an explosion, per unit of its size: a creeper's",
        "is 3, TNT's 4, a charged creeper's 6." })
    @Config.DefaultDouble(15)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double manaPerExplosionSize = 15;

    @Config.Comment("Mana a field of the default radius pays each time it pushes back a mob pressing on it.")
    @Config.DefaultDouble(5)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double manaPerShove = 5;

    @Config.Comment("Stamina lost per mana a field failed to cover when it shattered, on top of the draw itself.")
    @Config.DefaultDouble(2)
    @Config.RangeDouble(min = 0, max = 100)
    public static double shatterStaminaPerMana = 2;

    @Config.Comment("Damage assumed for a small fireball, as from a blaze or a dispenser's fire charge.")
    @Config.DefaultDouble(5)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double smallFireballDamage = 5;

    @Config.Comment("Damage assumed for a ghast's fireball's direct hit; its blast counts as an explosion on top.")
    @Config.DefaultDouble(6)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double largeFireballDamage = 6;

    @Config.Comment("Damage assumed for any other fireball, such as a wither skull.")
    @Config.DefaultDouble(8)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double otherFireballDamage = 8;

    @Config.Comment("Damage assumed for a thrown thing, such as a snowball, an egg or a potion.")
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double thrownDamage = 1;

    @Config.Comment("Damage assumed for any projectile not otherwise known.")
    @Config.DefaultDouble(4)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double unknownProjectileDamage = 4;

    @Config.Comment("Blocks past a field's edge its caster can go before it fades.")
    @Config.DefaultDouble(16)
    @Config.RangeDouble(min = 0, max = 1000)
    public static double tetherBlocks = 16;

    @Config.Comment("Ticks an unstable field flickers for, letting things through.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 200)
    public static int flickerTicks = 10;

    @Config.Comment("Base chance, each second, a field flickers, and a raising misfires, before strain and affinity.")
    @Config.DefaultDouble(0.03)
    @Config.RangeDouble(min = 0, max = 1)
    public static double instability = 0.03;

    @Config.Comment("Relative odds that a misfired raising fizzles: the mana is spent and no field rises.")
    @Config.DefaultDouble(0.5)
    @Config.RangeDouble(min = 0, max = 100)
    public static double fizzleWeight = 0.5;

    @Config.Comment("Relative odds that a misfired raising surges: the field rises, but strains its caster harder.")
    @Config.DefaultDouble(0.5)
    @Config.RangeDouble(min = 0, max = 100)
    public static double surgeWeight = 0.5;

    private ForcefieldConfig() {}
}
