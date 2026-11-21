package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.function.DoubleFunction;
import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/**
 * A channelled spell defined by its {@link MagicConfig.SpellTuning}: the mana of its weakest form, one property and at
 * most a second, each growing by its own amount for each doubling of the mana up to its cap, how the two become the
 * spell's modifiers, and what a backfire does.
 */
final class TunedChannel extends ChannelProfile {

    /** How a property reads and what shows it: its label's key, how a value is written, and an icon not its own. */
    static final class Shown {

        final String key;
        private DoubleFunction<String> format = ChannelProfile::number;
        private Supplier<Potion> status;
        private DoubleFunction<Item> item;
        private boolean whole;

        Shown(String key) {
            this.key = key;
        }

        Shown format(DoubleFunction<String> format) {
            this.format = format;
            return this;
        }

        /** The status the property is the level of, whose symbol shows it. */
        Shown status(Supplier<Potion> status) {
            this.status = status;
            return this;
        }

        Shown item(DoubleFunction<Item> item) {
            this.item = item;
            return this;
        }

        /** Counted in whole numbers, as minions or levels. */
        Shown whole() {
            whole = true;
            return this;
        }

        Property property(java.util.function.DoubleSupplier base, java.util.function.DoubleSupplier perDoubling,
            java.util.function.DoubleSupplier cap) {
            Property property = Property.of(key, base, perDoubling, cap)
                .format(format);
            if (status != null) property.status(status);
            if (item != null) property.item(item);
            return whole ? property.whole() : property;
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
    private final Modifiers modifiers;
    private final Reach reach;
    private final Backfire backfire;

    /** A spell tuned so; {@code second} is null for a spell with one property. */
    TunedChannel(Supplier<MagicConfig.SpellTuning> tuning, Shown main, Shown second, Modifiers modifiers, Reach reach,
        Backfire backfire) {
        super(properties(tuning, main, second));
        this.tuning = tuning;
        this.modifiers = modifiers;
        this.reach = reach;
        this.backfire = backfire;
    }

    private static Property[] properties(Supplier<MagicConfig.SpellTuning> tuning, Shown main, Shown second) {
        Property first = main
            .property(() -> tuning.get().mainBase, () -> tuning.get().mainPerDoubling, () -> tuning.get().mainCap);
        if (second == null) return new Property[] { first };
        return new Property[] { first,
            second.property(
                () -> tuning.get().secondBase,
                () -> tuning.get().secondPerDoubling,
                () -> tuning.get().secondCap) };
    }

    private double main(int notch) {
        return value(0, notch);
    }

    private double second(int notch) {
        return propertyCount() > 1 ? value(1, notch) : 0;
    }

    @Override
    protected double weakestMana() {
        return tuning.get().weakestMana;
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
    public SpellModifiers modifiers(int notch) {
        SpellModifiers.Builder builder = SpellModifiers.builder();
        modifiers.apply(builder, main(notch), second(notch));
        return builder.build();
    }

    @Override
    public double reach(int notch) {
        return reach.of(main(notch), second(notch));
    }

    @Override
    public void backfire(EntityPlayerMP caster, int notch) {
        backfire.apply(caster, tuning.get(), main(notch), second(notch));
    }
}
