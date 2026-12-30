package industries.angelic.uraltezauber.common.magic;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.StatCollector;

import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.config.MagicConfig;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;

/**
 * How a channelled spell is shaped: by the mana poured into it, and nothing else. The dial, Ctrl and the scroll wheel,
 * sets that mana in notches from the weakest form up, each a configurable share more than the last. Each property of
 * the spell that grows gains a fixed amount for each doubling of the mana, up to its cap if it has one. A tap casts the
 * wand's setting, the weakest form until the dial is turned.
 */
public abstract class ChannelProfile {

    /** The farthest the dial turns, far past any mage's outflux. */
    public static final int MAX_NOTCH = 64;

    private final Property[] properties;

    protected ChannelProfile(Property... properties) {
        this.properties = properties;
    }

    public final int propertyCount() {
        return properties.length;
    }

    public final Property property(int index) {
        return properties[index];
    }

    /** Mana the weakest form takes, with the spell cost knob at 1. */
    protected abstract double weakestMana();

    /** How many times the last each notch of the dial takes. */
    public static double notchFactor() {
        return Math.max(1.01, MagicConfig.manaNotch);
    }

    /** A notch on the dial: none below the weakest form, none past the farthest. */
    public static int clamp(int notch) {
        return Math.max(0, Math.min(MAX_NOTCH, notch));
    }

    /** Doublings of the weakest form's mana that a cast at this notch takes. */
    public static double doublings(int notch) {
        return clamp(notch) * Math.log(notchFactor()) / Math.log(2);
    }

    /** Mana a cast at this notch takes, with the spell cost knob at 1. */
    public final double mana(int notch) {
        return weakestMana() * Math.pow(notchFactor(), clamp(notch));
    }

    /** Mana a cast at this notch costs: its own, times the spell cost knob. */
    public final double cost(int notch) {
        return mana(notch) * MagicKnobsConfig.spellCost;
    }

    /** A property's value at this notch. */
    public final double value(int property, int notch) {
        return properties[property].at(doublings(notch));
    }

    /** What the HUD and the book show of the spell, a line each; by default, each property that grows on its own. */
    public List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < properties.length; i++)
            if (changes(i)) rows.add(new Row(new int[] { i }, i, -1, null, properties[i].key()));
        return rows;
    }

    /** An apparent gain on the curve may round away at every possible setting. */
    protected final boolean changes(int index) {
        return value(index, 0) != value(index, MAX_NOTCH);
    }

    /** The dial keeps its original prices and saved indices. Only a change in the spell earns a stop. */
    private boolean differs(int first, int second) {
        for (int i = 0; i < properties.length; i++) {
            if (value(i, first) != value(i, second)) return true;
        }
        return false;
    }

    public final boolean tunable() {
        return differs(0, MAX_NOTCH);
    }

    /** The cheapest setting that gives the requested result, including settings saved before a data change. */
    public final int firstEquivalent(int requested) {
        int notch = clamp(requested);
        while (notch > 0 && !differs(notch - 1, notch)) notch--;
        return notch;
    }

    /** Move one distinct form in either direction. At a limit the dial stays where it is. */
    public final int turn(int notch, int direction) {
        int current = firstEquivalent(notch);
        if (direction < 0) return firstEquivalent(current - 1);
        if (direction > 0) {
            for (int next = current + 1; next <= MAX_NOTCH; next++) if (differs(current, next)) return next;
        }
        return current;
    }

    public final int topNotch() {
        return firstEquivalent(MAX_NOTCH);
    }

    /** Every selectable form through the cap. Limit open-ended charts to four doublings, with at least one step. */
    public final int[] chartNotches() {
        int end = topNotch();
        for (Property property : properties) {
            if (property.grows() && !property.capped()) {
                int horizon = (int) Math.ceil(4 / doublings(1));
                end = Math.min(end, Math.max(horizon, turn(0, 1)));
                break;
            }
        }
        int[] stops = new int[end + 1];
        int count = 1;
        for (int i = 1; i <= end; i++) {
            if (differs(i - 1, i)) stops[count++] = i;
        }
        return java.util.Arrays.copyOf(stops, count);
    }

    /** Ticks a cast draws its mana over; it needs its cost divided by these of the caster's outflux each tick. */
    public int formationTicks() {
        return 1;
    }

    /** Outflux and wand conductivity needed at this setting. Most spells need just their actual draw per tick. */
    public double requiredFlux(int notch) {
        return cost(notch) / formationTicks();
    }

    /** How far the dial is turned, from 0 at the weakest form to 1 at three doublings. The wand's crystal shows it. */
    public double shaping(int notch) {
        return Math.min(1, doublings(notch) / 3);
    }

    /** The spell's usual modifiers that carry out a cast at this notch. */
    public abstract SpellModifiers modifiers(int notch);

    /** How far the spell flies at this notch, for a projectile; 0 for anything else. */
    public double reach(int notch) {
        return 0;
    }

    /** The radius of the area the spell will cover around its caster, for one that covers one; 0 otherwise. */
    public double area(int notch) {
        return 0;
    }

    /** The radius it will cover where it lands, for one placed at range, such as a cloud; 0 otherwise. */
    public double impactArea(int notch) {
        return 0;
    }

    /** Mana a sustained cast at this notch costs each second it stands; nothing for a spell cast and done. */
    public double upkeep(int notch) {
        return 0;
    }

    /**
     * Whether the spell is held and paid for as it goes, a second at a time: its mana is then so much a second, drawn
     * over its {@link #formationTicks() twenty ticks}.
     */
    public boolean continuous() {
        return false;
    }

    /** Whether the spell stays up and is paid for while it lasts, so that a tap lets it go. */
    public boolean sustained() {
        return false;
    }

    /** Carries out the spell, cast at this notch. */
    public boolean cast(EntityPlayerMP caster, SpellBehavior behavior, SpellCastContext context, int notch) {
        return behavior.cast(context);
    }

    /** Recoil of a backfire on the caster, for spells that have one. */
    public void backfire(EntityPlayerMP caster, int notch) {}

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
     * One property of a spell: its value at the weakest form, what it gains for each doubling of the mana, and its cap,
     * each read as it is needed so that the config may change them; how it reads; and the icon that shows it, when not
     * its own.
     */
    public static final class Property {

        private final String key;
        private final DoubleSupplier base, perDoubling, cap;
        private DoubleSupplier exponent = () -> 1;
        private boolean whole;
        private DoubleUnaryOperator effective = DoubleUnaryOperator.identity();
        private DoubleFunction<String> format = ChannelProfile::number;
        private Supplier<Potion> status;
        private DoubleFunction<Item> item;
        private Item iconItem;
        private String icon;
        private BiFunction<EntityPlayer, Double, List<PotionEffect>> touches;

        private Property(String key, DoubleSupplier base, DoubleSupplier perDoubling, DoubleSupplier cap) {
            this.key = key;
            this.base = base;
            this.perDoubling = perDoubling;
            this.cap = cap;
        }

        /** A property that grows by {@code perDoubling} a doubling, up to {@code cap}, or without one at 0 or less. */
        public static Property of(String key, DoubleSupplier base, DoubleSupplier perDoubling, DoubleSupplier cap) {
            return new Property(key, base, perDoubling, cap);
        }

        /** A property that stays what it is, however much mana is poured in. */
        public static Property fixed(String key, DoubleSupplier value) {
            return new Property(key, value, () -> 0, () -> 0);
        }

        /** Grows by {@code perDoubling} times the doublings raised to {@code exponent}: less than 1 eases off. */
        public Property eased(DoubleSupplier exponent) {
            this.exponent = exponent;
            return this;
        }

        /** The power its doublings are raised to. */
        public double exponent() {
            double value = exponent.getAsDouble();
            return value > 0 && Double.isFinite(value) ? value : 1;
        }

        /** Counted in whole numbers, rounding down, as a number of minions or a level. */
        public Property whole() {
            whole = true;
            return this;
        }

        /** Map the growth curve to what the spell can actually produce, in the same units as the HUD. */
        Property effective(DoubleUnaryOperator effective) {
            this.effective = effective;
            return this;
        }

        public Property format(DoubleFunction<String> format) {
            this.format = format;
            return this;
        }

        /** The status this property is the level of, whose symbol then shows it. */
        public Property status(Supplier<Potion> status) {
            this.status = status;
            return this;
        }

        /** An item whose icon shows each value, such as the pickaxe of a tool level, in place of a number. */
        public Property item(DoubleFunction<Item> item) {
            this.item = item;
            return this;
        }

        /** An item whose icon shows the property beside its number, where no icon of the sheet does. */
        public Property icon(Item item) {
            this.iconItem = item;
            return this;
        }

        /** Whether its item shows the value itself, so that no number is written beside it. */
        public boolean itemShowsValue() {
            return item != null;
        }

        /**
         * The statuses on this player it could touch, in the order it reaches them, such as the effects a cure would
         * lift: a value of n touches the first n. Shown instead of its icon where there is a player to ask.
         */
        public Property touches(BiFunction<EntityPlayer, Double, List<PotionEffect>> touches) {
            this.touches = touches;
            return this;
        }

        /** The statuses on this player it could touch, or null for a property that shows none. */
        public List<PotionEffect> touched(EntityPlayer player, double value) {
            return touches == null || player == null ? null : touches.apply(player, value);
        }

        /** The icon that shows it, when not the one its key names. */
        public Property icon(String icon) {
            this.icon = icon;
            return this;
        }

        /** Names the property's label. */
        public String key() {
            return key;
        }

        /** Names the icon that shows it, unless its status or an item does. */
        public String icon() {
            return icon != null ? icon : key;
        }

        public double base() {
            return base.getAsDouble();
        }

        public double perDoubling() {
            return Math.max(0, perDoubling.getAsDouble());
        }

        /** The most it reaches, or infinity when it has no cap. */
        public double cap() {
            double value = cap.getAsDouble();
            return value > 0 ? Math.max(base(), value) : Double.POSITIVE_INFINITY;
        }

        /** Whether it counts in whole numbers, as minions or levels. */
        public boolean isWhole() {
            return whole;
        }

        public boolean capped() {
            return cap() < Double.POSITIVE_INFINITY;
        }

        /** Whether it grows with the mana at all. */
        public boolean grows() {
            return perDoubling() > 0 && cap() > base();
        }

        /** Its value after so many doublings of the weakest form's mana. */
        public double at(double doublings) {
            double value = Math.min(cap(), base() + perDoubling() * Math.pow(Math.max(0, doublings), exponent()));
            return effective.applyAsDouble(whole ? Math.floor(value + 1.0E-9) : value);
        }

        /** A value as the player reads it, such as "15" for damage. */
        public String value(double value) {
            return format.apply(value);
        }

        public Potion status() {
            return status == null ? null : status.get();
        }

        /** The item that shows it at this value, or null for an icon of the sheet or a status. */
        public Item item(double value) {
            return item != null ? item.apply(value) : iconItem;
        }

        /** A value alone, with its unit, such as "30s", for beside the property's icon. */
        public String brief(double value) {
            return StatCollector.translateToLocalFormatted("uraltezauber.channel." + key + ".short", value(value));
        }

        /** "Damage: 15", localised. */
        public String describe(double value) {
            return StatCollector.translateToLocalFormatted("uraltezauber.channel." + key, value(value));
        }
    }

    /**
     * One line of the HUD and the book: the property whose value it shows, a status level shown beside it, and the
     * others that grow with it, shown when it is pointed at in the book. A line about a status shows its symbol.
     */
    public static final class Row {

        private final int[] members;
        private final int main, level;
        private final Supplier<Potion> status;
        private final String key;

        /** {@code key} names the line in the lang file, unless it is about a status, which names it. */
        public Row(int[] members, int main, int level, Supplier<Potion> status, String key) {
            this.members = members;
            this.main = main;
            this.level = level;
            this.status = status;
            this.key = key;
        }

        /** Every property in the line, the one it shows first. */
        public int[] members() {
            return members;
        }

        public int main() {
            return main;
        }

        /** The status level shown beside the main value, or -1. */
        public int level() {
            return level;
        }

        /** The status the line is about, or null. */
        public Potion status() {
            return status == null ? null : status.get();
        }

        /** The line's name, as a player reads it. */
        public String name() {
            Potion potion = status();
            if (potion != null) return StatCollector.translateToLocal(potion.getName());
            return StatCollector.translateToLocal("uraltezauber.channel." + key + ".name");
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
        return getClass().getSimpleName() + "(" + weakestMana() + " mana at its weakest)";
    }
}
