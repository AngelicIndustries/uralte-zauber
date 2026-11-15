package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayerMP;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityForcefield;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/**
 * Forcefield, an advanced spell: its radius. It snaps up at once, for more mana in one tick than an apprentice wand
 * lets through; it then stays up for as long as its caster pays its upkeep, each blow it stops is drawn from them at
 * once, and a tap lets it go.
 */
public final class ForcefieldChannel extends ChannelProfile {

    public static final int RADIUS = 0;
    static final int RADIUS_STEPS = 5, DEFAULT_RADIUS = 1;
    private static final double MIN_RADIUS = 2, DEFAULT_RADIUS_BLOCKS = 3;

    ForcefieldChannel() {
        super(0.03, 0.5, 0, 0.5, new Stat("radius", RADIUS_STEPS, DEFAULT_RADIUS) {

            @Override
            public String value(int step) {
                return number(radius(step));
            }
        });
    }

    static double radius(int step) {
        return MIN_RADIUS + step;
    }

    /** Mana a field of this radius costs each second it stays up. */
    public static double upkeep(double radius) {
        return 0.5 * radius * radius;
    }

    /**
     * How many times a radius 3 field's mana a field of this radius pays to stop a blow: a wide field is thin, a tight
     * one strong.
     */
    public static double thinness(double radius) {
        return radius / DEFAULT_RADIUS_BLOCKS;
    }

    /** How far a field of this radius is pushed past the tap default, from 0 to 1. */
    public static double shaping(double radius) {
        return Math.max(0, Math.min(1, (radius - DEFAULT_RADIUS_BLOCKS) / DEFAULT_RADIUS_BLOCKS));
    }

    @Override
    public double baseCost(int[] steps) {
        return 25 + 10 * radius(steps[RADIUS]);
    }

    @Override
    public double shaping(int[] steps) {
        return shaping(radius(steps[RADIUS]));
    }

    @Override
    public SpellModifiers modifiers(int[] steps) {
        return SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.BLAST_RADIUS, radius(steps[RADIUS]) / DEFAULT_RADIUS_BLOCKS)
            .build();
    }

    @Override
    public double area(int[] steps) {
        return radius(steps[RADIUS]);
    }

    @Override
    public double previewScale(int[] steps) {
        return radius(steps[RADIUS]) / DEFAULT_RADIUS_BLOCKS;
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
