package industries.angelic.uraltezauber.api.spell;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import net.minecraft.util.ResourceLocation;

/**
 * How a spell is channelled from its caster's reserve, from the {@code "channel"} block of its data: the mana of its
 * weakest form, which of its base properties grow as more mana is poured in and how, where it reaches, and how it
 * misfires. A spell without one is cast from wand mana.
 */
public final class ChannelDefinition {

    private final double weakestMana;
    private final Double minimumFlux;
    private final List<Growth> grows;
    private final Double reach;
    private final ResourceLocation reachProperty, areaProperty, impactAreaProperty;
    private final Backfire backfire;
    private final Double instability, fizzleWeight, backfireWeight, surgeWeight, backfireShare;
    private final boolean sustained, flatUpkeep;
    private final Double upkeepShare;
    private final List<ResourceLocation> lasts;

    private ChannelDefinition(Builder builder) {
        if (!(builder.weakestMana > 0) || Double.isInfinite(builder.weakestMana)) {
            throw new IllegalArgumentException("weakest_mana must be a positive number");
        }
        weakestMana = builder.weakestMana;
        minimumFlux = requireOptionalNonNegative(builder.minimumFlux, "minimum_flux");
        grows = Collections.unmodifiableList(new ArrayList<>(builder.grows));
        reach = builder.reach;
        reachProperty = builder.reachProperty;
        areaProperty = builder.areaProperty;
        impactAreaProperty = builder.impactAreaProperty;
        backfire = builder.backfire;
        instability = builder.instability;
        fizzleWeight = builder.fizzleWeight;
        backfireWeight = builder.backfireWeight;
        surgeWeight = builder.surgeWeight;
        backfireShare = builder.backfireShare;
        sustained = builder.sustained;
        upkeepShare = builder.upkeepShare;
        flatUpkeep = builder.flatUpkeep;
        lasts = Collections.unmodifiableList(new ArrayList<>(builder.lasts));
    }

    public static Builder builder(double weakestMana) {
        return new Builder(weakestMana);
    }

    /** Mana the weakest form takes, with the spell cost knob at 1. */
    public double getWeakestMana() {
        return weakestMana;
    }

    /** Minimum outflux and wand conductivity at the weakest setting, independent of mana spent. */
    public Double getMinimumFlux() {
        return minimumFlux;
    }

    /** The base properties that grow with the mana, in the order the spell lists them. */
    public List<Growth> getGrows() {
        return grows;
    }

    /** A fixed reach in blocks, or {@code null} when a property gives it. */
    public Double getReach() {
        return reach;
    }

    /** The property whose value is the reach, when no fixed reach is given; {@code null} for the default. */
    public ResourceLocation getReachProperty() {
        return reachProperty;
    }

    /** The property whose value is the radius it covers where it lands, or {@code null} for none. */
    public ResourceLocation getImpactAreaProperty() {
        return impactAreaProperty;
    }

    /** Whether what the spell makes stands while its caster pays an upkeep, and goes when they tap. */
    public boolean isSustained() {
        return sustained;
    }

    /** The share of its raising mana a sustained spell costs each second, or {@code null} for the default. */
    public Double getUpkeepShare() {
        return upkeepShare;
    }

    /**
     * Whether a sustained spell's upkeep stays that of its weakest cast however far the dial is turned, as for a light,
     * whose dial buys only reach: the reach costs at the cast, not while it stands.
     */
    public boolean isUpkeepFlat() {
        return flatUpkeep;
    }

    /** The durations a sustained spell gives for as long as it is paid for, such as a buff's. */
    public List<ResourceLocation> getLasts() {
        return lasts;
    }

    /** The property whose value is the radius it covers around its caster, or {@code null} for none. */
    public ResourceLocation getAreaProperty() {
        return areaProperty;
    }

    /** What a backfire does to the caster, or {@code null} for nothing beyond the lost mana. */
    public Backfire getBackfire() {
        return backfire;
    }

    /** Each of these is {@code null} where the spell keeps the shared default. */
    public Double getInstability() {
        return instability;
    }

    public Double getFizzleWeight() {
        return fizzleWeight;
    }

    public Double getBackfireWeight() {
        return backfireWeight;
    }

    public Double getSurgeWeight() {
        return surgeWeight;
    }

    public Double getBackfireShare() {
        return backfireShare;
    }

    /**
     * One property that grows: by {@code perDoubling} for each doubling of the mana, up to {@code cap}, each
     * {@code null} for the default of its kind; the status it belongs to, for a status's duration or level; whether it
     * is shown; and whether its growth eases off the more mana is poured in, as a radius's does.
     */
    public static final class Growth {

        private final ResourceLocation property;
        private final Double perDoubling, cap;
        private final String status;
        private final boolean shown, eased;

        public Growth(ResourceLocation property, Double perDoubling, Double cap, String status) {
            this(property, perDoubling, cap, status, true);
        }

        /** {@code shown} false for a property that grows out of sight, too small a thing for the dial or the book. */
        public Growth(ResourceLocation property, Double perDoubling, Double cap, String status, boolean shown) {
            this(property, perDoubling, cap, status, shown, false);
        }

        public Growth(ResourceLocation property, Double perDoubling, Double cap, String status, boolean shown,
            boolean eased) {
            this.eased = eased;
            this.property = Objects.requireNonNull(property, "property");
            this.perDoubling = requireOptionalNonNegative(perDoubling, "per_doubling");
            this.cap = requireOptionalNonNegative(cap, "cap");
            this.status = status;
            this.shown = shown;
        }

        public ResourceLocation getProperty() {
            return property;
        }

        public Double getPerDoubling() {
            return perDoubling;
        }

        public Double getCap() {
            return cap;
        }

        public String getStatus() {
            return status;
        }

        /** Whether the dial and the book show it. */
        public boolean isShown() {
            return shown;
        }

        /** Whether its growth eases off as more mana is poured in, along the same curve as a radius's. */
        public boolean isEased() {
            return eased;
        }
    }

    /** A backfire of a named kind, with its own numbers and names. */
    public static final class Backfire {

        private final String kind;
        private final Map<String, Object> parameters;

        public Backfire(String kind, Map<String, Object> parameters) {
            this.kind = Objects.requireNonNull(kind, "kind");
            Map<String, Object> copy = new LinkedHashMap<>();
            parameters.forEach((key, value) -> {
                if (!(value instanceof Double) && !(value instanceof String)) {
                    throw new IllegalArgumentException("backfire." + key + " must be a number or a string");
                }
                copy.put(key, value);
            });
            this.parameters = Collections.unmodifiableMap(copy);
        }

        public String getKind() {
            return kind;
        }

        public Map<String, Object> getParameters() {
            return parameters;
        }

        public double number(String key, double fallback) {
            return parameters.get(key) instanceof Double value ? value : fallback;
        }

        public String string(String key) {
            return parameters.get(key) instanceof String value ? value : null;
        }
    }

    public static final class Builder {

        private final double weakestMana;
        private Double minimumFlux;
        private final List<Growth> grows = new ArrayList<>();
        private Double reach;
        private ResourceLocation reachProperty, areaProperty, impactAreaProperty;
        private Backfire backfire;
        private Double instability, fizzleWeight, backfireWeight, surgeWeight, backfireShare;
        private boolean sustained, flatUpkeep;
        private Double upkeepShare;
        private final List<ResourceLocation> lasts = new ArrayList<>();

        private Builder(double weakestMana) {
            this.weakestMana = weakestMana;
        }

        public Builder minimumFlux(double flux) {
            minimumFlux = flux;
            return this;
        }

        public Builder grow(Growth growth) {
            for (Growth existing : grows) if (existing.property.equals(growth.property))
                throw new IllegalArgumentException("Duplicate growth of " + growth.property);
            grows.add(growth);
            return this;
        }

        public Builder reach(double reach) {
            this.reach = requireOptionalNonNegative(reach, "reach");
            reachProperty = null;
            return this;
        }

        public Builder reach(ResourceLocation property) {
            reachProperty = Objects.requireNonNull(property, "property");
            reach = null;
            return this;
        }

        public Builder area(ResourceLocation property) {
            areaProperty = property;
            return this;
        }

        public Builder impactArea(ResourceLocation property) {
            impactAreaProperty = property;
            return this;
        }

        /**
         * Makes the spell sustained, paying {@code upkeepShare} of its raising mana a second, or the default; the
         * durations in {@code lasts} then last for as long as it is paid for.
         */
        public Builder sustained(Double upkeepShare, List<ResourceLocation> lasts) {
            sustained = true;
            this.upkeepShare = requireOptionalNonNegative(upkeepShare, "upkeep_share");
            this.lasts.clear();
            this.lasts.addAll(lasts);
            return this;
        }

        /** Keeps a sustained spell's upkeep at that of its weakest cast, whatever the dial buys. */
        public Builder flatUpkeep(boolean flat) {
            flatUpkeep = flat;
            return this;
        }

        public Builder backfire(Backfire backfire) {
            this.backfire = backfire;
            return this;
        }

        public Builder misfires(Double instability, Double fizzleWeight, Double backfireWeight, Double surgeWeight,
            Double backfireShare) {
            if (instability != null && instability > 1)
                throw new IllegalArgumentException("instability must be at most 1");
            this.instability = requireOptionalNonNegative(instability, "instability");
            this.fizzleWeight = requireOptionalNonNegative(fizzleWeight, "fizzle");
            this.backfireWeight = requireOptionalNonNegative(backfireWeight, "backfire");
            this.surgeWeight = requireOptionalNonNegative(surgeWeight, "surge");
            this.backfireShare = requireOptionalNonNegative(backfireShare, "share");
            return this;
        }

        public ChannelDefinition build() {
            return new ChannelDefinition(this);
        }
    }

    private static Double requireOptionalNonNegative(Double value, String name) {
        if (value != null && (!Double.isFinite(value) || value < 0)) {
            throw new IllegalArgumentException(name + " must be a non-negative number");
        }
        return value;
    }
}
