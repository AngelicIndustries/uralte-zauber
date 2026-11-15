package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;

import org.fentanylsolutions.uraltezauber.config.MagicKnobsConfig;

/** The big knobs of {@link MagicKnobsConfig} by name, for {@code /uzmagic knob} and the editor. */
public enum MagicKnob {

    SPELL_COST("spell_cost", 0.01, () -> MagicKnobsConfig.spellCost, value -> MagicKnobsConfig.spellCost = value),
    STAMINA_COST("stamina_cost", 0.01, () -> MagicKnobsConfig.staminaCost,
        value -> MagicKnobsConfig.staminaCost = value),
    HEALTH_COST("health_cost", 0, () -> MagicKnobsConfig.healthCost, value -> MagicKnobsConfig.healthCost = value),
    WAND_CONDUCTIVITY("wand_conductivity", 0.01, () -> MagicKnobsConfig.wandConductivity,
        value -> MagicKnobsConfig.wandConductivity = value),
    WAND_BURST("wand_burst", 0.01, () -> MagicKnobsConfig.wandBurst, value -> MagicKnobsConfig.wandBurst = value),
    OUTFLUX("outflux", 0.01, () -> MagicKnobsConfig.outflux, value -> MagicKnobsConfig.outflux = value),
    INFLUX("influx", 0.01, () -> MagicKnobsConfig.influx, value -> MagicKnobsConfig.influx = value),
    RESERVE("reserve", 0.01, () -> MagicKnobsConfig.reserve, value -> MagicKnobsConfig.reserve = value),
    MISFIRES("misfires", 0, () -> MagicKnobsConfig.misfires, value -> MagicKnobsConfig.misfires = value);

    /** The largest any knob turns to, as the config allows. */
    public static final double MAX = 100;

    private final String serializedName;
    private final double min;
    private final DoubleSupplier getter;
    private final DoubleConsumer setter;

    MagicKnob(String serializedName, double min, DoubleSupplier getter, DoubleConsumer setter) {
        this.serializedName = serializedName;
        this.min = min;
        this.getter = getter;
        this.setter = setter;
    }

    public String getSerializedName() {
        return serializedName;
    }

    public String getTranslationKey() {
        return "uraltezauber.magic_knob." + serializedName;
    }

    public double get() {
        return getter.getAsDouble();
    }

    /** Turns the knob, within the range the config allows. */
    public void set(double value) {
        if (Double.isNaN(value)) return;
        setter.accept(Math.max(min, Math.min(MAX, value)));
    }

    /** By its name, or null. */
    public static MagicKnob fromName(String name) {
        String key = name.trim()
            .toLowerCase(Locale.ROOT);
        for (MagicKnob knob : values()) if (knob.serializedName.equals(key)) return knob;
        return null;
    }
}
