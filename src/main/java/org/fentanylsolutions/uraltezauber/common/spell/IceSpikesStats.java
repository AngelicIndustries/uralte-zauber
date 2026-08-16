package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;

/** Resolved and bounded values shared by one Ice Spikes cluster. */
public final class IceSpikesStats {

    private static final double MAX_RANGE = 1024;
    private static final double MAX_EFFECT_RADIUS = 64;
    private static final int MAX_SPIKES = 256;

    private final double range;
    private final double effectRadius;
    private final int spikeCount;
    private final double damage;
    private final int effectDuration;
    private final int effectStrength;

    public static IceSpikesStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new IceSpikesStats(
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            profile
                .scale(BuiltInSpellProperties.ICE_SPIKE_COUNT, BuiltInSpellModifiers.BLAST_RADIUS, SpellRounding.FLOOR),
            profile.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
    }

    IceSpikesStats(double range, double effectRadius, int spikeCount, double damage, int effectDuration,
        int effectStrength) {
        this.range = range;
        this.effectRadius = effectRadius;
        this.spikeCount = spikeCount;
        this.damage = damage;
        this.effectDuration = effectDuration;
        this.effectStrength = effectStrength;
    }

    public boolean isSupported() {
        return range > 0 && range <= MAX_RANGE
            && Double.isFinite(range)
            && effectRadius >= 0
            && effectRadius <= MAX_EFFECT_RADIUS
            && Double.isFinite(effectRadius)
            && spikeCount >= 0
            && spikeCount <= MAX_SPIKES
            && damage >= 0
            && damage <= Float.MAX_VALUE
            && Double.isFinite(damage)
            && effectDuration >= 0
            && effectStrength >= 0;
    }

    public double getRange() {
        return range;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public int getSpikeCount() {
        return spikeCount;
    }

    public double getDamage() {
        return damage;
    }

    public int getEffectDuration() {
        return effectDuration;
    }

    public int getEffectStrength() {
        return effectStrength;
    }
}
