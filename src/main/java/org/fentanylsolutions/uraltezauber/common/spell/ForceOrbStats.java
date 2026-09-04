package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;

/** Resolved and bounded official Force Orb projectile values. */
public final class ForceOrbStats {

    private static final double MAX_RANGE = 1024;
    private static final double MAX_BLAST_RADIUS = 64;
    private static final double MAX_BLAST_MULTIPLIER = 16;

    private final double range;
    private final double damage;
    private final double blastRadius;
    private final double blastMultiplier;

    public static ForceOrbStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new ForceOrbStats(
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.scale(BuiltInSpellProperties.BLAST_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            profile.getModifiers()
                .get(BuiltInSpellModifiers.BLAST_RADIUS));
    }

    ForceOrbStats(double range, double damage, double blastRadius, double blastMultiplier) {
        this.range = range;
        this.damage = damage;
        this.blastRadius = blastRadius;
        this.blastMultiplier = blastMultiplier;
    }

    public double getRange() {
        return range;
    }

    public double getDamage() {
        return damage;
    }

    public double getBlastRadius() {
        return blastRadius;
    }

    public double getBlastMultiplier() {
        return blastMultiplier;
    }

    public boolean isSupported() {
        return range > 0 && range <= MAX_RANGE
            && Double.isFinite(range)
            && damage >= 0
            && damage <= Float.MAX_VALUE
            && Double.isFinite(damage)
            && blastRadius >= 0
            && blastRadius <= MAX_BLAST_RADIUS
            && Double.isFinite(blastRadius)
            && blastMultiplier >= 0
            && blastMultiplier <= MAX_BLAST_MULTIPLIER
            && Double.isFinite(blastMultiplier);
    }
}
