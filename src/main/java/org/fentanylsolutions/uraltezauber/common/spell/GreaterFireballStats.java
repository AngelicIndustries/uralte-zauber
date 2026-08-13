package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;

/** Bounded resolved values for one Greater Fireball launch. */
public final class GreaterFireballStats {

    private static final double MAX_RANGE = 1024;
    private static final double MAX_EXPLOSION_POWER = 64;
    private static final double MAX_BLAST_MULTIPLIER = 16;

    private final double range;
    private final double damage;
    private final int burnDuration;
    private final double explosionPower;
    private final double blastMultiplier;

    public static GreaterFireballStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new GreaterFireballStats(
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.BURN_DURATION),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.EXPLOSION_POWER),
            profile.getModifiers()
                .get(BuiltInSpellModifiers.BLAST_RADIUS));
    }

    public GreaterFireballStats(double range, double damage, int burnDuration, double explosionPower,
        double blastMultiplier) {
        this.range = range;
        this.damage = damage;
        this.burnDuration = burnDuration;
        this.explosionPower = explosionPower;
        this.blastMultiplier = blastMultiplier;
    }

    public boolean isSupported() {
        return range > 0 && range <= MAX_RANGE
            && Double.isFinite(range)
            && damage >= 0
            && damage <= Float.MAX_VALUE
            && Double.isFinite(damage)
            && burnDuration >= 0
            && explosionPower >= 0
            && explosionPower <= MAX_EXPLOSION_POWER
            && Double.isFinite(explosionPower)
            && blastMultiplier >= 0
            && blastMultiplier <= MAX_BLAST_MULTIPLIER
            && Double.isFinite(blastMultiplier);
    }

    public double getRange() {
        return range;
    }

    public float getDamage() {
        return (float) damage;
    }

    public int getBurnDuration() {
        return burnDuration;
    }

    public float getExplosionPower() {
        return (float) explosionPower;
    }

    public float getBlastMultiplier() {
        return (float) blastMultiplier;
    }
}
