package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;

/** Resolved official Poison Bomb values shared by spell, item, and dispenser launches. */
public final class PoisonBombStats {

    private static final double MAX_RANGE = 1024;
    private static final double MAX_EFFECT_RADIUS = 64;
    private static final double MAX_BLAST_MULTIPLIER = 16;

    private final double range;
    private final double directDamage;
    private final double splashDamage;
    private final double effectRadius;
    private final int directEffectDuration;
    private final int directEffectStrength;
    private final int splashEffectDuration;
    private final int splashEffectStrength;
    private final double blastMultiplier;

    public static PoisonBombStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new PoisonBombStats(
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.scale(BuiltInSpellProperties.DIRECT_DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.scale(BuiltInSpellProperties.SPLASH_DAMAGE, BuiltInSpellModifiers.POTENCY),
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
            profile.getModifiers()
                .get(BuiltInSpellModifiers.BLAST_RADIUS));
    }

    public static PoisonBombStats base(SpellDefinition definition) {
        return resolve(ResolvedSpellProfile.resolve(definition, SpellModifiers.empty()));
    }

    private PoisonBombStats(double range, double directDamage, double splashDamage, double effectRadius,
        int directEffectDuration, int directEffectStrength, int splashEffectDuration, int splashEffectStrength,
        double blastMultiplier) {
        this.range = range;
        this.directDamage = directDamage;
        this.splashDamage = splashDamage;
        this.effectRadius = effectRadius;
        this.directEffectDuration = directEffectDuration;
        this.directEffectStrength = directEffectStrength;
        this.splashEffectDuration = splashEffectDuration;
        this.splashEffectStrength = splashEffectStrength;
        this.blastMultiplier = blastMultiplier;
    }

    public double getRange() {
        return range;
    }

    public double getDirectDamage() {
        return directDamage;
    }

    public double getSplashDamage() {
        return splashDamage;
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

    public double getBlastMultiplier() {
        return blastMultiplier;
    }

    public boolean isSupported() {
        return range > 0 && range <= MAX_RANGE
            && Double.isFinite(range)
            && directDamage >= 0
            && directDamage <= Float.MAX_VALUE
            && Double.isFinite(directDamage)
            && splashDamage >= 0
            && splashDamage <= Float.MAX_VALUE
            && Double.isFinite(splashDamage)
            && effectRadius >= 0
            && effectRadius <= MAX_EFFECT_RADIUS
            && Double.isFinite(effectRadius)
            && directEffectDuration >= 0
            && directEffectStrength >= 0
            && splashEffectDuration >= 0
            && splashEffectStrength >= 0
            && blastMultiplier >= 0
            && blastMultiplier <= MAX_BLAST_MULTIPLIER
            && Double.isFinite(blastMultiplier);
    }
}
