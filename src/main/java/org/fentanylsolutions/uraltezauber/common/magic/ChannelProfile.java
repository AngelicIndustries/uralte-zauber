package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.Arrays;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.StatCollector;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;

/**
 * How a channelled spell is shaped: up to three stats, each stepped up and down while charging. A tap casts the shape
 * last used; holding the use key enters charge mode, where the stats are tuned and a click casts them.
 */
public abstract class ChannelProfile {

    private final Stat[] stats;
    private final double instability;
    private final double fizzleWeight, backfireWeight, surgeWeight;

    protected ChannelProfile(double instability, double fizzleWeight, double backfireWeight, double surgeWeight,
        Stat... stats) {
        if (stats.length == 0 || stats.length > 3)
            throw new IllegalArgumentException("A channel has one to three stats");
        this.stats = stats;
        this.instability = instability;
        this.fizzleWeight = fizzleWeight;
        this.backfireWeight = backfireWeight;
        this.surgeWeight = surgeWeight;
    }

    public final int statCount() {
        return stats.length;
    }

    public final Stat stat(int index) {
        return stats[index];
    }

    /** The tap default: every stat at its default step. */
    public final int[] defaults() {
        int[] steps = new int[stats.length];
        for (int i = 0; i < stats.length; i++) steps[i] = stats[i].defaultStep;
        return steps;
    }

    /** A shape every stat of which is in range; missing stats take their default. */
    public final int[] clamp(int[] steps) {
        int[] clamped = defaults();
        if (steps != null) for (int i = 0; i < Math.min(steps.length, stats.length); i++)
            clamped[i] = Math.max(0, Math.min(stats[i].steps - 1, steps[i]));
        return clamped;
    }

    /** A stat's share of its range, from 0 at its lowest step to 1 at its highest. */
    protected final double share(int[] steps, int stat) {
        return stats[stat].steps <= 1 ? 0 : (double) steps[stat] / (stats[stat].steps - 1);
    }

    /** Mana the shape costs before the caster's affinity. */
    public abstract double baseCost(int[] steps);

    /** How far the shape is pushed past the tap default, from 0 to 1: the furthest any stat goes. */
    public double shaping(int[] steps) {
        double furthest = 0;
        for (int i = 0; i < stats.length; i++) {
            Stat stat = stats[i];
            int room = stat.steps - 1 - stat.defaultStep;
            if (room > 0) furthest = Math.max(furthest, (double) Math.max(0, steps[i] - stat.defaultStep) / room);
        }
        return furthest;
    }

    /** The spell's usual modifiers that carry out the shape. */
    public abstract SpellModifiers modifiers(int[] steps);

    /** How far the shaped spell flies, for a projectile; 0 for anything else. */
    public double reach(int[] steps) {
        return 0;
    }

    /** How big the spell's preview is drawn, 1 being its tap default. */
    public double previewScale(int[] steps) {
        return 1;
    }

    /** The picture of the spell drawn above the crosshair while it is shown, scaled by {@link #previewScale}. */
    public net.minecraft.util.ResourceLocation previewTexture() {
        return null;
    }

    /** The radius of the area the spell will cover around its caster, for one that covers one; 0 otherwise. */
    public double area(int[] steps) {
        return 0;
    }

    /** Whether the spell stays up and is paid for while it lasts, so that a tap lets it go. */
    public boolean sustained() {
        return false;
    }

    /** Ends the caster's sustained spell, returning whether there was one. */
    public boolean dispel(EntityPlayerMP caster) {
        return false;
    }

    /** Carries out the shaped spell. */
    public boolean cast(EntityPlayerMP caster, SpellBehavior behavior, SpellCastContext context, int[] steps) {
        return behavior.cast(context);
    }

    /** Recoil of a backfire on the caster, for spells that have one. */
    public void backfire(EntityPlayerMP caster, int[] steps) {}

    public double instability() {
        return instability;
    }

    /** Picks a misfire from this spell's weights, given a uniform roll in [0, 1). */
    public Misfire misfire(double roll) {
        double total = fizzleWeight + backfireWeight + surgeWeight, pick = roll * total;
        if (pick < fizzleWeight) return Misfire.FIZZLE;
        if (pick < fizzleWeight + backfireWeight) return Misfire.BACKFIRE;
        return Misfire.SURGE;
    }

    /** One tunable stat: how many steps it has, where a tap leaves it, and how a step reads. */
    public abstract static class Stat {

        private final String key;
        private final int steps, defaultStep;

        protected Stat(String key, int steps, int defaultStep) {
            this.key = key;
            this.steps = steps;
            this.defaultStep = defaultStep;
        }

        public int steps() {
            return steps;
        }

        public int defaultStep() {
            return defaultStep;
        }

        /** The step's value as the player reads it, such as "15" for damage. */
        public abstract String value(int step);

        /** "Damage: 15", localised. */
        public String describe(int step) {
            return StatCollector.translateToLocalFormatted("uraltezauber.channel." + key, value(step));
        }
    }

    public enum Misfire {
        /** The mana is spent and nothing happens. */
        FIZZLE,
        /** A weak version of the spell turns on its caster. */
        BACKFIRE,
        /** The spell goes off, but its draw strains three times as hard. */
        SURGE
    }

    static String number(double value) {
        return value == Math.rint(value) ? Integer.toString((int) value)
            : String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + Arrays.toString(defaults());
    }
}
