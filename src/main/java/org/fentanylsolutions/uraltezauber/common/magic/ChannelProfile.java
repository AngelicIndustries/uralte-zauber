package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.Arrays;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.util.StatCollector;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.config.MagicKnobsConfig;

/**
 * How a channelled spell is shaped: one or two stats, each stepped up and down while tuning. A tap casts the wand's
 * tuning, or its wielder's sweet spot; holding Ctrl enters tuning mode, where the stats are tuned and a click casts
 * them.
 */
public abstract class ChannelProfile {

    private final Stat[] stats;

    protected ChannelProfile(Stat... stats) {
        // Ctrl and scrolling tunes the first, with Shift the second
        if (stats.length == 0 || stats.length > 2) throw new IllegalArgumentException("A channel has one or two stats");
        this.stats = stats;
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
        for (int i = 0; i < stats.length; i++) steps[i] = stats[i].defaultStep();
        return steps;
    }

    /** The weakest form: every stat at its lowest step. */
    public final int[] weakest() {
        return new int[stats.length];
    }

    /** A shape every stat of which is in range; missing stats take their default. */
    public final int[] clamp(int[] steps) {
        int[] clamped = defaults();
        if (steps != null) for (int i = 0; i < Math.min(steps.length, stats.length); i++)
            clamped[i] = Math.max(0, Math.min(stats[i].steps() - 1, steps[i]));
        return clamped;
    }

    /** A stat's share of its range, from 0 at its lowest step to 1 at its highest. */
    protected final double share(int[] steps, int stat) {
        return stats[stat].steps() <= 1 ? 0 : (double) steps[stat] / (stats[stat].steps() - 1);
    }

    /** Mana the shape costs with the spell cost knob at 1. */
    protected abstract double mana(int[] steps);

    /** Mana the shape costs: its own, times the spell cost knob. */
    public final double cost(int[] steps) {
        return mana(steps) * MagicKnobsConfig.spellCost;
    }

    /**
     * The stat an untuned wand raises as far as its wielder's outflux and the wand let it, or -1 to keep every stat at
     * its default, as for a spell whose cost goes on.
     */
    public int sweetSpotStat() {
        return 0;
    }

    /** Ticks a cast draws its mana over; it needs its cost divided by these of the caster's outflux each tick. */
    public int formationTicks() {
        return 1;
    }

    /**
     * How far the shape is pushed past the tap default, from 0 to 1: the furthest any stat goes. The wand's crystal
     * shows it.
     */
    public double shaping(int[] steps) {
        double furthest = 0;
        for (int i = 0; i < stats.length; i++) {
            Stat stat = stats[i];
            int room = stat.steps() - 1 - stat.defaultStep();
            if (room > 0) furthest = Math.max(furthest, (double) Math.max(0, steps[i] - stat.defaultStep()) / room);
        }
        return furthest;
    }

    /** The spell's usual modifiers that carry out the shape. */
    public abstract SpellModifiers modifiers(int[] steps);

    /** How far the shaped spell flies, for a projectile; 0 for anything else. */
    public double reach(int[] steps) {
        return 0;
    }

    /** How big the spell's impact preview is drawn, 1 being its tap default. */
    public double previewScale(int[] steps) {
        return 1;
    }

    /** The radius of the area the spell will cover around its caster, for one that covers one; 0 otherwise. */
    public double area(int[] steps) {
        return 0;
    }

    /** Mana a sustained shape costs each second it stands; nothing for a spell that is cast and done. */
    public double upkeep(int[] steps) {
        return 0;
    }

    /** Whether the spell stays up and is paid for while it lasts, so that a tap lets it go. */
    public boolean sustained() {
        return false;
    }

    /** Ends the caster's sustained spell, returning whether there was one; quietly when a new one replaces it. */
    public boolean dispel(EntityPlayerMP caster, boolean replacing) {
        return false;
    }

    /** Carries out the shaped spell. */
    public boolean cast(EntityPlayerMP caster, SpellBehavior behavior, SpellCastContext context, int[] steps) {
        return behavior.cast(context);
    }

    /** Recoil of a backfire on the caster, for spells that have one. */
    public void backfire(EntityPlayerMP caster, int[] steps) {}

    /** The spell's own chance to misfire, before strain, composure and affinity. */
    public abstract double instability();

    /** How likely each misfire is against the others: a fizzle, a backfire, a surge. */
    protected abstract double[] misfireWeights();

    /** Picks a misfire from this spell's weights, given a uniform roll in [0, 1). */
    public Misfire misfire(double roll) {
        double[] weights = misfireWeights();
        double fizzle = Math.max(0, weights[0]), backfire = Math.max(0, weights[1]), surge = Math.max(0, weights[2]);
        double total = fizzle + backfire + surge, pick = roll * total;
        if (total <= 0 || pick < fizzle) return Misfire.FIZZLE;
        if (pick < fizzle + backfire) return Misfire.BACKFIRE;
        return Misfire.SURGE;
    }

    /**
     * One tunable stat: how many steps it has and where an untuned shape leaves it, both read as they are needed, so
     * that the config may change them, and how a step reads.
     */
    public abstract static class Stat {

        private final String key;
        private final java.util.function.IntSupplier steps, defaultStep;

        protected Stat(String key, java.util.function.IntSupplier steps, java.util.function.IntSupplier defaultStep) {
            this.key = key;
            this.steps = steps;
            this.defaultStep = defaultStep;
        }

        public int steps() {
            return Math.max(1, steps.getAsInt());
        }

        public int defaultStep() {
            return Math.max(0, Math.min(steps() - 1, defaultStep.getAsInt()));
        }

        /** Names the stat's label and its icon. */
        public String key() {
            return key;
        }

        /** The step's value as the player reads it, such as "15" for damage. */
        public abstract String value(int step);

        /** The status this stat is how long of, whose own icon then shows it; null for any other stat. */
        public Potion status() {
            return null;
        }

        /** An item whose icon shows the step, such as the pickaxe of a tool level; null for a stat with its own. */
        public Item item(int step) {
            return null;
        }

        /** The step's value alone, with its unit, such as "30s", for beside the stat's icon. */
        public String brief(int step) {
            return StatCollector.translateToLocalFormatted("uraltezauber.channel." + key + ".short", value(step));
        }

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

    /** A value as the player reads it: whole, or to a tenth. */
    public static String number(double value) {
        return value == Math.rint(value) ? Integer.toString((int) value)
            : String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + Arrays.toString(defaults());
    }
}
