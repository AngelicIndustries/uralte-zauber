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
 * Forcefield, an advanced spell: its radius, as {@link MagicConfig.Forcefield} sets it. It snaps up at once, for more
 * mana in
 * one tick than an apprentice wand lets through; it then stays up for as long as its caster pays its upkeep, each blow
 * it stops is drawn from them at once, and a tap lets it go.
 */
public final class ForcefieldChannel extends ChannelProfile {

    public static final int RADIUS = 0;
    /** The spell data's own effect radius, which the blast radius modifier scales. */
    private static final double SPELL_RADIUS = 3;

    ForcefieldChannel() {
        super(
            new Stat(
                "radius",
                () -> MagicConfig.forcefield.maxRadius - MagicConfig.forcefield.minRadius + 1,
                () -> MagicConfig.forcefield.defaultRadius - MagicConfig.forcefield.minRadius) {

                @Override
                public String value(int step) {
                    return number(radius(step));
                }
            });
    }

    static double radius(int step) {
        return MagicConfig.forcefield.minRadius + step;
    }

    /** Mana a field of this radius costs each second it stays up. */
    @Override
    public double upkeep(int[] steps) {
        return upkeep(radius(clamp(steps)[0]));
    }

    public static double upkeep(double radius) {
        return MagicConfig.forcefield.upkeepPerRadiusSquared * radius * radius * MagicKnobsConfig.spellCost;
    }

    /**
     * Mana a field of this radius pays to stop a blow a default field would stop for {@code force}: thinned with its
     * radius, times the spell cost knob.
     */
    public static double blow(double force, double radius) {
        return force * thinness(radius) * MagicKnobsConfig.spellCost;
    }

    /**
     * How many times a default field's mana a field of this radius pays to stop a blow: a wide field is thin, a tight
     * one strong.
     */
    public static double thinness(double radius) {
        return radius / MagicConfig.forcefield.defaultRadius;
    }

    /** How far a field of this radius is pushed past the default one, from 0 to 1 at twice its radius. */
    public static double shaping(double radius) {
        double standard = MagicConfig.forcefield.defaultRadius;
        return Math.max(0, Math.min(1, (radius - standard) / standard));
    }

    @Override
    protected double mana(int[] steps) {
        return MagicConfig.forcefield.raiseMana + MagicConfig.forcefield.raiseManaPerRadius * radius(steps[RADIUS]);
    }

    @Override
    public double shaping(int[] steps) {
        return shaping(radius(steps[RADIUS]));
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
    public SpellModifiers modifiers(int[] steps) {
        return SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.BLAST_RADIUS, radius(steps[RADIUS]) / SPELL_RADIUS)
            .build();
    }

    @Override
    public double area(int[] steps) {
        return radius(steps[RADIUS]);
    }

    @Override
    public double previewScale(int[] steps) {
        return radius(steps[RADIUS]) / MagicConfig.forcefield.defaultRadius;
    }

    /** Its upkeep goes on as long as it stands, so an untuned field keeps its default radius. */
    @Override
    public int sweetSpotStat() {
        return -1;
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
    public boolean cast(EntityPlayerMP caster, SpellBehavior behavior, SpellCastContext context, int[] steps) {
        return EntityForcefield.raiseSustained(
            context,
            context.getProfile()
                .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS));
    }
}
