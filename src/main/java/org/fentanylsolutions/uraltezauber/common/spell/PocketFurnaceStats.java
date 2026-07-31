package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;

/** Resolved placement, lifetime, capacity, and cooking values for Pocket Furnace. */
public final class PocketFurnaceStats {

    private static final double MAX_RANGE = 1024;
    private static final double MAX_EFFECT_RADIUS = 64;
    private static final int MAX_CAPACITY = 100_000;
    private static final int MAX_LIFETIME = 72_000;
    private static final int MAX_COOK_TIME = 72_000;

    private final double range;
    private final double effectRadius;
    private final int capacity;
    private final int lifetime;
    private final int cookTime;

    public static PocketFurnaceStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new PocketFurnaceStats(
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            profile.scale(BuiltInSpellProperties.ITEMS_SMELTED, BuiltInSpellModifiers.POTENCY, SpellRounding.FLOOR),
            profile.scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.COOK_TIME));
    }

    PocketFurnaceStats(double range, double effectRadius, int capacity, int lifetime, int cookTime) {
        this.range = range;
        this.effectRadius = effectRadius;
        this.capacity = capacity;
        this.lifetime = lifetime;
        this.cookTime = cookTime;
    }

    public double getRange() {
        return range;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getLifetime() {
        return lifetime;
    }

    public int getCookTime() {
        return cookTime;
    }

    public boolean isSupported() {
        return range > 0 && range <= MAX_RANGE
            && Double.isFinite(range)
            && effectRadius > 0
            && effectRadius <= MAX_EFFECT_RADIUS
            && Double.isFinite(effectRadius)
            && capacity > 0
            && capacity <= MAX_CAPACITY
            && lifetime > 0
            && lifetime <= MAX_LIFETIME
            && cookTime > 0
            && cookTime <= MAX_COOK_TIME;
    }
}
