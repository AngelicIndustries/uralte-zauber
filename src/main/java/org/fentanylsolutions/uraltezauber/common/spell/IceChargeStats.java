package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;

/** Resolved Ice Charge and released Ice Shard values for one cast. */
public final class IceChargeStats {

    private static final double MAX_RANGE = 1024;
    private static final double MAX_EFFECT_RADIUS = 64;
    private static final double MAX_BLAST_MULTIPLIER = 16;
    private static final int MAX_ICE_SHARDS = 256;

    private final double range;
    private final double damage;
    private final double effectRadius;
    private final int directEffectDuration;
    private final int directEffectStrength;
    private final int splashEffectDuration;
    private final int splashEffectStrength;
    private final int iceShards;
    private final double blastMultiplier;
    private final double shardDamage;
    private final int shardEffectDuration;
    private final int shardEffectStrength;

    public static IceChargeStats resolve(ResolvedSpellProfile profile, SpellDefinition iceShardDefinition) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(iceShardDefinition, "iceShardDefinition");
        double potency = profile.getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        return new IceChargeStats(
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.DIRECT_EFFECT_DURATION),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.DIRECT_EFFECT_STRENGTH),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.SPLASH_EFFECT_DURATION),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.SPLASH_EFFECT_STRENGTH),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.ICE_SHARDS),
            profile.getModifiers()
                .get(BuiltInSpellModifiers.BLAST_RADIUS),
            iceShardDefinition.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE) * potency,
            iceShardDefinition.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION),
            iceShardDefinition.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
    }

    IceChargeStats(double range, double damage, double effectRadius, int directEffectDuration, int directEffectStrength,
        int splashEffectDuration, int splashEffectStrength, int iceShards, double blastMultiplier, double shardDamage,
        int shardEffectDuration, int shardEffectStrength) {
        this.range = range;
        this.damage = damage;
        this.effectRadius = effectRadius;
        this.directEffectDuration = directEffectDuration;
        this.directEffectStrength = directEffectStrength;
        this.splashEffectDuration = splashEffectDuration;
        this.splashEffectStrength = splashEffectStrength;
        this.iceShards = iceShards;
        this.blastMultiplier = blastMultiplier;
        this.shardDamage = shardDamage;
        this.shardEffectDuration = shardEffectDuration;
        this.shardEffectStrength = shardEffectStrength;
    }

    public boolean isSupported() {
        return range > 0 && range <= MAX_RANGE
            && Double.isFinite(range)
            && finiteFloat(damage)
            && effectRadius >= 0
            && effectRadius <= MAX_EFFECT_RADIUS
            && Double.isFinite(effectRadius)
            && directEffectDuration >= 0
            && directEffectStrength >= 0
            && splashEffectDuration >= 0
            && splashEffectStrength >= 0
            && iceShards >= 0
            && iceShards <= MAX_ICE_SHARDS
            && blastMultiplier >= 0
            && blastMultiplier <= MAX_BLAST_MULTIPLIER
            && Double.isFinite(blastMultiplier)
            && finiteFloat(shardDamage)
            && shardEffectDuration >= 0
            && shardEffectStrength >= 0;
    }

    private static boolean finiteFloat(double value) {
        return value >= 0 && value <= Float.MAX_VALUE && Double.isFinite(value);
    }

    public double getRange() {
        return range;
    }

    public double getDamage() {
        return damage;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public int getDirectEffectDuration() {
        return directEffectDuration;
    }

    public int getDirectEffectStrength() {
        return directEffectStrength;
    }

    public int getSplashEffectDuration() {
        return splashEffectDuration;
    }

    public int getSplashEffectStrength() {
        return splashEffectStrength;
    }

    public int getIceShards() {
        return iceShards;
    }

    public double getBlastMultiplier() {
        return blastMultiplier;
    }

    public double getShardDamage() {
        return shardDamage;
    }

    public int getShardEffectDuration() {
        return shardEffectDuration;
    }

    public int getShardEffectStrength() {
        return shardEffectStrength;
    }
}
