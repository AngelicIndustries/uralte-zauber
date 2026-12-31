package industries.angelic.uraltezauber.common.magic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;

import industries.angelic.uraltezauber.api.spell.ChannelDefinition;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.api.spell.property.SpellPropertyKey;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SixthSenseStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.spell.TimeDilation;
import industries.angelic.uraltezauber.common.spell.behavior.CureEffectsBehavior;
import industries.angelic.uraltezauber.config.MagicConfig;

/**
 * A channelled spell as its data defines it: the {@code "channel"} block of its spell JSON names the mana of its
 * weakest form and which base properties grow. A cast sets each of those properties outright to its value at the
 * dial's notch; the spell's behaviour reads them as it reads any other.
 */
final class DataChannel extends ChannelProfile {

    private static final ResourceLocation RANGE = new ResourceLocation("uraltezauber", "range");
    /** Properties no icon of the sheet shows, by an item that does. */
    private static final java.util.Map<String, Item> ITEMS = new java.util.HashMap<>();

    static {
        ITEMS.put("minimum_teleport_distance", Items.ender_pearl);
        ITEMS.put("maximum_teleport_distance", Items.ender_pearl);
        // In the book; the HUD shows the very effects a cast would lift
        ITEMS.put("effects_cured", Items.glass_bottle);
        ITEMS.put("hunger_points", Items.bread);
        ITEMS.put("saturation_modifier", Items.golden_carrot);
        ITEMS.put("reversed_effects", Items.fermented_spider_eye);
        ITEMS.put("items_smelted", Items.iron_ingot);
        ITEMS.put("explosion_power", Items.gunpowder);
        ITEMS.put("extra_ticks", Items.clock);
        ITEMS.put("slow_time_strength", Items.clock);
        ITEMS.put("ice_shards", Items.snowball);
        ITEMS.put("ice_spike_count", Items.snowball);
        ITEMS.put("ember_count", Items.blaze_powder);
        ITEMS.put("shot_count", Items.arrow);
        ITEMS.put("lightning_bolts", Items.glowstone_dust);
        ITEMS.put("decay_patches_spawned", Items.rotten_flesh);
    }

    private final SpellDefinition definition;
    private final ChannelDefinition channel;
    private final SpellPropertyKey<?>[] keys;
    /** For each property that grows, how many of the units a player reads one of its own makes. */
    private final double[] scales;
    private final GrowthKind[] kinds;
    /** Held and paid for as it goes, its mana so much a second. */
    private final boolean continuous;

    DataChannel(SpellDefinition definition) {
        this(definition, new Layout(definition));
    }

    private DataChannel(SpellDefinition definition, Layout layout) {
        super(layout.properties);
        this.definition = definition;
        this.channel = definition.getChannel();
        this.keys = layout.keys;
        this.scales = layout.scales;
        this.kinds = layout.kinds;
        this.continuous = SpellCasting.behaviors()
            .get(definition.getBehaviorId()) instanceof ContinuousSpellBehavior;
    }

    @Override
    public boolean continuous() {
        return continuous;
    }

    /** Turning the dial scales the minimum alongside the spell, without making it a payment. */
    @Override
    public double requiredFlux(int notch) {
        Double minimum = channel.getMinimumFlux();
        double draw = super.requiredFlux(notch);
        return minimum == null ? draw : Math.max(draw, minimum * Math.pow(notchFactor(), clamp(notch)));
    }

    /** A held spell draws a second's mana over a second. */
    @Override
    public int formationTicks() {
        return continuous ? 20 : 1;
    }

    /** The properties that grow, as a player reads them, with the defaults of their kind where the spell names none. */
    private static final class Layout {

        private final Property[] properties;
        private final SpellPropertyKey<?>[] keys;
        private final double[] scales;
        private final GrowthKind[] kinds;

        private Layout(SpellDefinition definition) {
            int count = definition.getChannel()
                .getGrows()
                .size();
            properties = new Property[count];
            keys = new SpellPropertyKey<?>[count];
            scales = new double[count];
            kinds = new GrowthKind[count];
            for (int i = 0; i < count; i++) {
                ChannelDefinition.Growth growth = definition.getChannel()
                    .getGrows()
                    .get(i);
                SpellPropertyKey<?> key = definition.getBaseProperties()
                    .key(growth.getProperty());
                String name = growth.getProperty()
                    .getResourcePath();
                GrowthKind kind = GrowthKind.of(name);
                double base = baseOf(definition, key), scale = kind.scale(base);
                keys[i] = key;
                scales[i] = scale;
                kinds[i] = kind;
                Property property = Property
                    .of(
                        name,
                        () -> base * scale,
                        () -> (growth.getPerDoubling() != null ? growth.getPerDoubling() : kind.perDoubling(base))
                            * scale,
                        () -> (growth.getCap() != null ? growth.getCap() : kind.cap(base)) * scale)
                    .icon(GrowthKind.icon(name));
                if (kind.whole(key.getValueType() == Integer.class)) property.whole();
                if (key == BuiltInSpellProperties.BARRIER_WIDTH) {
                    // The centre piece plus an equal number on either side.
                    property.effective(width -> 2 * Math.floor((width - 1) / 2) + 1);
                } else if (key == BuiltInSpellProperties.EFFECT_RADIUS
                    && SpellIds.SIXTH_SENSE.equals(definition.getBehaviorId())) {
                        property.effective(radius -> SixthSenseStats.dialRadius(base, radius));
                    } else if (kind == GrowthKind.TICKS && key.getValueType() == Integer.class) {
                        property.effective(seconds -> Math.floor(seconds * 20 + 1.0E-9) / 20);
                    }
                // Radii, and any property the spell marks so, grow along the eased curve
                if (kind == GrowthKind.RADIUS || growth.isEased())
                    property.eased(() -> MagicConfig.easedGrowthExponent);
                if (name.equals("extra_ticks")) property.format(v -> "×" + (1 + (int) v));
                if (name.equals("slow_time_strength")) property.format(v -> "1/" + TimeDilation.intervalFor((int) v));
                if (kind == GrowthKind.LEVEL) property.format(DataChannel::roman);
                if (name.equals("harvest_level")) property.format(DataChannel::toolLevel)
                    .item(DataChannel::pickaxe);
                Item item = ITEMS.get(name);
                if (item != null) property.icon(item);
                // A level shows as its status; a duration keeps the hourglass, its status beside it in its row
                if (growth.getStatus() != null && kind == GrowthKind.LEVEL) {
                    String status = growth.getStatus();
                    property.status(() -> ChannelBackfires.potion(status));
                }
                if (name.equals("effects_cured"))
                    property.touches((player, value) -> CureEffectsBehavior.curable(player));
                properties[i] = property;
            }
        }
    }

    private static double baseOf(SpellDefinition definition, SpellPropertyKey<?> key) {
        Object value = definition.getBaseProperties()
            .require(key);
        return value instanceof Number number ? number.doubleValue() : 0;
    }

    SpellDefinition definition() {
        return definition;
    }

    @Override
    protected double weakestMana() {
        return channel.getWeakestMana();
    }

    @Override
    public double instability() {
        return channel.getInstability() != null ? channel.getInstability() : MagicConfig.spellInstability;
    }

    @Override
    protected double[] misfireWeights() {
        return new double[] { channel.getFizzleWeight() != null ? channel.getFizzleWeight() : MagicConfig.fizzleWeight,
            channel.getBackfireWeight() != null ? channel.getBackfireWeight() : MagicConfig.backfireWeight,
            channel.getSurgeWeight() != null ? channel.getSurgeWeight() : MagicConfig.surgeWeight };
    }

    /** Share of a spell's damage, healing or burning that a backfire turns on its caster. */
    double backfireShare() {
        return channel.getBackfireShare() != null ? channel.getBackfireShare() : MagicConfig.backfireShare;
    }

    /**
     * The properties that grow, a line for each thing a player weighs: one for the damage however many kinds it
     * deals, one for the reach, one for the area, and one for each status, its duration and level together.
     */
    @Override
    public List<Row> rows() {
        Map<String, List<Integer>> groups = new LinkedHashMap<>();
        for (int i = 0; i < keys.length; i++) {
            // Some grow out of sight, too small a thing to show
            if (changes(i) && channel.getGrows()
                .get(i)
                .isShown())
                groups.computeIfAbsent(group(i), unused -> new ArrayList<>())
                    .add(i);
        }
        List<Row> rows = new ArrayList<>();
        for (Map.Entry<String, List<Integer>> group : groups.entrySet()) {
            List<Integer> members = group.getValue();
            int main = members.get(0), level = -1;
            for (int i : members) if (kinds[i] != GrowthKind.LEVEL) {
                main = i;
                break;
            }
            for (int i : members) if (i != main && kinds[i] == GrowthKind.LEVEL) {
                level = i;
                break;
            }
            // A status whose duration lasts while it is sustained shows only its level
            if (level < 0 && kinds[main] == GrowthKind.LEVEL
                && group.getKey()
                    .startsWith("status:"))
                level = main;
            // The line shows the main property first, then the rest in their order
            int[] order = new int[members.size()];
            order[0] = main;
            int next = 1;
            for (int i : members) if (i != main) order[next++] = i;
            String status = channel.getGrows()
                .get(main)
                .getStatus();
            String key = members.size() > 1 && !group.getKey()
                .startsWith("status:") ? group.getKey()
                    : keys[main].getId()
                        .getResourcePath();
            rows.add(new Row(order, main, level, status == null ? null : () -> ChannelBackfires.potion(status), key));
        }
        return rows;
    }

    /** Which line a property shares: its status's, the damage's, the reach's, the area's, a chain's, or its own. */
    private String group(int index) {
        String status = channel.getGrows()
            .get(index)
            .getStatus(),
            name = keys[index].getId()
                .getResourcePath();
        if (status != null) return "status:" + status;
        if (kinds[index] == GrowthKind.DAMAGE && !name.equals("health")) return "damage";
        if (name.equals("range")) return "reach";
        if (GrowthKind.icon(name)
            .equals("radius")) return "radius";
        // How far an arc leaps and how many it reaches
        if (name.startsWith("secondary_") || name.startsWith("tertiary_")) return "chain";
        if (name.endsWith("teleport_distance")) return "teleport";
        return name;
    }

    @Override
    public SpellModifiers modifiers(int notch) {
        SpellModifiers.Builder builder = SpellModifiers.builder();
        for (int i = 0; i < keys.length; i++) {
            double amount = value(i, notch) / scales[i];
            builder.set(keys[i], amount);
            // Keep the individual creature's own attacks, attributes and any equipped charms in play.
            if (keys[i] == BuiltInSpellProperties.SUMMON_POWER) {
                builder.multiply(BuiltInSpellModifiers.POTENCY, amount);
                builder.multiply(BuiltInSpellModifiers.MINION_HEALTH, amount);
            }
        }
        // What a sustained spell gives lasts while it is paid for, topped up as it is
        if (channel.isSustained()) for (ResourceLocation id : channel.getLasts()) {
            SpellPropertyKey<?> key = definition.getBaseProperties()
                .key(id);
            if (key != null) builder.set(key, SustainedCasts.SUSTAINED_TICKS);
        }
        return builder.build();
    }

    @Override
    public double reach(int notch) {
        if (channel.getReach() != null) return channel.getReach();
        return own(channel.getReachProperty() != null ? channel.getReachProperty() : RANGE, notch);
    }

    @Override
    public double area(int notch) {
        return channel.getAreaProperty() == null ? 0 : own(channel.getAreaProperty(), notch);
    }

    @Override
    public double impactArea(int notch) {
        return channel.getImpactAreaProperty() == null ? 0 : own(channel.getImpactAreaProperty(), notch);
    }

    @Override
    public boolean sustained() {
        return channel.isSustained();
    }

    /** A sustained spell costs a share of the mana that raised it each second it stands. */
    @Override
    public double upkeep(int notch) {
        if (!channel.isSustained()) return 0;
        return upkeepShare() * cost(channel.isUpkeepFlat() ? 0 : notch);
    }

    private double upkeepShare() {
        return channel.getUpkeepShare() != null ? channel.getUpkeepShare() : MagicConfig.sustainedUpkeepShare;
    }

    @Override
    public boolean cast(EntityPlayerMP caster, SpellBehavior behavior, SpellCastContext context, int notch) {
        if (!channel.isSustained()) return behavior.cast(context);
        // What a stronger target made it cost to raise, as a creature taken over, it costs to keep, in the same share
        return SustainedCasts.raise(
            caster,
            definition.getId(),
            () -> channel.isUpkeepFlat() ? upkeep(notch) : Math.max(upkeep(notch), upkeepShare() * CastPayment.paid()),
            definition.getElement(),
            () -> behavior.cast(context));
    }

    @Override
    public void backfire(EntityPlayerMP caster, int notch) {
        if (channel.getBackfire() != null) ChannelBackfires.apply(caster, channel.getBackfire(), this, notch);
    }

    /** A property's value at this notch in its own unit, whether it grows or not; 0 when the spell has none. */
    double own(ResourceLocation id, int notch) {
        for (int i = 0; i < keys.length; i++) if (keys[i].getId()
            .equals(id)) return value(i, notch) / scales[i];
        SpellPropertyKey<?> key = definition.getBaseProperties()
            .key(id);
        return key == null ? 0 : baseOf(definition, key);
    }

    /** A property's value at this notch as a player reads it: seconds for ticks, a multiple for a bare strength. */
    double read(ResourceLocation id, int notch) {
        for (int i = 0; i < keys.length; i++) if (keys[i].getId()
            .equals(id)) return value(i, notch);
        SpellPropertyKey<?> key = definition.getBaseProperties()
            .key(id);
        if (key == null) return 0;
        double base = baseOf(definition, key);
        return base * GrowthKind.of(id.getResourcePath())
            .scale(base);
    }

    /** The first damage or healing property, which a backfire turns on its caster by default; null for none. */
    ResourceLocation harm() {
        for (SpellPropertyKey<?> key : definition.getBaseProperties()
            .asMap()
            .keySet()) {
            if (GrowthKind.of(
                key.getId()
                    .getResourcePath())
                == GrowthKind.DAMAGE) return key.getId();
        }
        return null;
    }

    /** A level as a status names it, from 0 for I. */
    static String roman(double level) {
        String[] numerals = { "I", "II", "III", "IV", "V", "VI", "VII", "VIII" };
        int index = (int) Math.round(level);
        return index >= 0 && index < numerals.length ? numerals[index] : number(level + 1);
    }

    /** The pickaxe of a tool level. */
    private static Item pickaxe(double level) {
        return switch ((int) Math.round(level)) {
            case 0 -> Items.wooden_pickaxe;
            case 1 -> Items.stone_pickaxe;
            case 2 -> Items.iron_pickaxe;
            default -> Items.diamond_pickaxe;
        };
    }

    private static String toolLevel(double level) {
        return switch ((int) Math.round(level)) {
            case 0 -> "wood";
            case 1 -> "stone";
            case 2 -> "iron";
            default -> "diamond";
        };
    }

    @Override
    public String toString() {
        return "DataChannel(" + definition.getId() + ", " + weakestMana() + " mana at its weakest)";
    }
}
