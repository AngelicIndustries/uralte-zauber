package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.function.DoubleFunction;
import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

import com.github.bsideup.jabel.Desugar;

/**
 * A channelled spell defined by its {@link MagicConfig.SpellTuning}: a main stat whose every step adds the same and
 * costs {@code mainStepFactor} times the last, at most one second stat whose steps cost {@code secondMana}, each
 * further
 * one {@code secondStepFactor} times the last, how the two become the spell's modifiers, and what a backfire does.
 */
final class TunedChannel extends ChannelProfile {

    /**
     * How a stat reads: its label's key and its value as text; the status it is how long of, if any; and an item whose
     * icon shows its value, if any.
     */
    @Desugar
    record Shown(String key, DoubleFunction<String> value, Supplier<Potion> status, DoubleFunction<Item> item) {

        Shown(String key, DoubleFunction<String> value) {
            this(key, value, null, null);
        }
    }

    interface Modifiers {

        void apply(SpellModifiers.Builder builder, double main, double second);
    }

    interface Reach {

        double of(double main, double second);
    }

    interface Backfire {

        void apply(EntityPlayerMP caster, MagicConfig.SpellTuning tuning, double main, double second);
    }

    private final Supplier<MagicConfig.SpellTuning> tuning;
    private final boolean climbs;
    private final Modifiers modifiers;
    private final Reach reach;
    private final Backfire backfire;

    /**
     * A spell tuned so; {@code climbs} when an untuned wand should raise its main stat to the sweet spot, as for damage
     * and healing, rather than keep the weakest form. {@code second} is null for a spell with one stat.
     */
    TunedChannel(Supplier<MagicConfig.SpellTuning> tuning, boolean climbs, Shown main, Shown second,
        Modifiers modifiers, Reach reach, Backfire backfire) {
        super(stats(tuning, main, second));
        this.tuning = tuning;
        this.climbs = climbs;
        this.modifiers = modifiers;
        this.reach = reach;
        this.backfire = backfire;
    }

    private static Stat[] stats(Supplier<MagicConfig.SpellTuning> tuning, Shown main, Shown second) {
        Stat first = new Stat(main.key(), () -> tuning.get().mainSteps + 1, () -> 0) {

            @Override
            public String value(int step) {
                return main.value()
                    .apply(mainAt(tuning.get(), step));
            }

            @Override
            public Potion status() {
                return main.status() == null ? null
                    : main.status()
                        .get();
            }

            @Override
            public Item item(int step) {
                return main.item() == null ? null
                    : main.item()
                        .apply(mainAt(tuning.get(), step));
            }
        };
        if (second == null) return new Stat[] { first };
        return new Stat[] { first, new Stat(second.key(), () -> tuning.get().secondSteps + 1, () -> 0) {

            @Override
            public String value(int step) {
                return second.value()
                    .apply(secondAt(tuning.get(), step));
            }

            @Override
            public Potion status() {
                return second.status() == null ? null
                    : second.status()
                        .get();
            }

            @Override
            public Item item(int step) {
                return second.item() == null ? null
                    : second.item()
                        .apply(secondAt(tuning.get(), step));
            }
        } };
    }

    static double mainAt(MagicConfig.SpellTuning tuning, int step) {
        return tuning.mainBase + tuning.mainPerStep * step;
    }

    static double secondAt(MagicConfig.SpellTuning tuning, int step) {
        return tuning.secondBase + tuning.secondPerStep * step;
    }

    /** What {@code steps} steps of the second stat cost together. */
    static double secondCost(MagicConfig.SpellTuning tuning, int steps) {
        if (steps <= 0) return 0;
        double factor = tuning.secondStepFactor;
        return factor <= 1 + 1.0E-9 ? tuning.secondMana * steps
            : tuning.secondMana * (Math.pow(factor, steps) - 1) / (factor - 1);
    }

    private double main(int[] steps) {
        return mainAt(tuning.get(), steps[0]);
    }

    private double second(int[] steps) {
        return statCount() > 1 ? secondAt(tuning.get(), steps[1]) : 0;
    }

    @Override
    protected double mana(int[] steps) {
        MagicConfig.SpellTuning t = tuning.get();
        return t.weakestMana * Math.pow(t.mainStepFactor, steps[0]) + (statCount() > 1 ? secondCost(t, steps[1]) : 0);
    }

    @Override
    public int sweetSpotStat() {
        return climbs ? 0 : -1;
    }

    @Override
    public double instability() {
        return tuning.get().instability;
    }

    @Override
    protected double[] misfireWeights() {
        MagicConfig.SpellTuning t = tuning.get();
        return new double[] { t.fizzleWeight, t.backfireWeight, t.surgeWeight };
    }

    @Override
    public SpellModifiers modifiers(int[] steps) {
        SpellModifiers.Builder builder = SpellModifiers.builder();
        modifiers.apply(builder, main(steps), second(steps));
        return builder.build();
    }

    @Override
    public double reach(int[] steps) {
        return reach.of(main(steps), second(steps));
    }

    @Override
    public void backfire(EntityPlayerMP caster, int[] steps) {
        backfire.apply(caster, tuning.get(), main(steps), second(steps));
    }
}
