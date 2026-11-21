package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayerMP;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityForcefield;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;
import org.fentanylsolutions.uraltezauber.config.MagicKnobsConfig;

/**
 * Forcefield, an advanced spell: its radius, as {@link MagicConfig.Forcefield} sets it, growing with the mana poured
 * in.
 * It snaps up at once, for more mana in one tick than an apprentice wand lets through; it then stays up for as long as
 * its caster pays its upkeep, each blow it stops is drawn from them at once, and a tap lets it go. A wider field is
 * thinner, so each blow costs it more.
 */
public final class ForcefieldChannel extends ChannelProfile {

    /** The spell data's own effect radius, which the blast radius modifier scales. */
    private static final double SPELL_RADIUS = 3;

    ForcefieldChannel() {
        super(
            Property.of(
                "radius",
                () -> MagicConfig.forcefield.minRadius,
                () -> MagicConfig.forcefield.radiusPerDoubling,
                () -> MagicConfig.forcefield.maxRadius));
    }

    private double radius(int notch) {
        return value(0, notch);
    }

    /** Mana a field raised at this notch costs each second it stays up. */
    @Override
    public double upkeep(int notch) {
        return upkeepFor(radius(notch));
    }

    /** Mana a field of this radius costs each second it stays up. */
    public static double upkeepFor(double radius) {
        return MagicConfig.forcefield.upkeepPerRadiusSquared * radius * radius * MagicKnobsConfig.spellCost;
    }

    /**
     * Mana a field of this radius pays to stop a blow a field of the reference radius would stop for {@code force}:
     * thinned with its radius, times the spell cost knob.
     */
    public static double blow(double force, double radius) {
        return force * thinness(radius) * MagicKnobsConfig.spellCost;
    }

    /**
     * How many times a reference field's mana a field of this radius pays to stop a blow: a wide field is thin, a tight
     * one strong.
     */
    public static double thinness(double radius) {
        return radius / MagicConfig.forcefield.referenceRadius;
    }

    /** How far a field of this radius has grown, from 0 at the smallest to 1 at the largest. */
    public static double shapingFor(double radius) {
        double least = MagicConfig.forcefield.minRadius, most = MagicConfig.forcefield.maxRadius;
        return most <= least ? 0 : Math.max(0, Math.min(1, (radius - least) / (most - least)));
    }

    @Override
    protected double weakestMana() {
        return MagicConfig.forcefield.weakestMana;
    }

    @Override
    public double shaping(int notch) {
        return shapingFor(radius(notch));
    }

    @Override
    public double instability() {
        return MagicConfig.forcefield.instability;
    }

    @Override
    protected double[] misfireWeights() {
        return new double[] { MagicConfig.forcefield.fizzleWeight, 0, MagicConfig.forcefield.surgeWeight };
    }

    @Override
    public SpellModifiers modifiers(int notch) {
        return SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.BLAST_RADIUS, radius(notch) / SPELL_RADIUS)
            .build();
    }

    @Override
    public double area(int notch) {
        return radius(notch);
    }

    @Override
    public boolean sustained() {
        return true;
    }

    @Override
    public boolean dispel(EntityPlayerMP caster, boolean replacing) {
        EntityForcefield field = EntityForcefield.sustainedBy(caster);
        if (field == null) return false;
        field.release(replacing ? null : "message.uraltezauber.forcefield.released");
        return true;
    }

    @Override
    public boolean cast(EntityPlayerMP caster, SpellBehavior behavior, SpellCastContext context, int notch) {
        return EntityForcefield.raiseSustained(
            context,
            context.getProfile()
                .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS));
    }
}
