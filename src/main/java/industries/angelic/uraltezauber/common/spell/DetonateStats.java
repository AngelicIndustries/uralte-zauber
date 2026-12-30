package industries.angelic.uraltezauber.common.spell;

import java.util.Objects;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;

/** Resolved and bounded values for one Detonate cast. */
public final class DetonateStats {

    private static final double MAX_BLAST_RADIUS = 64;
    private final double maxDamage;
    private final double blastRadius;
    private final double potency;

    public static DetonateStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new DetonateStats(
            profile.base(BuiltInSpellProperties.MAX_DAMAGE),
            profile.scale(BuiltInSpellProperties.BLAST_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            profile.getModifiers()
                .get(BuiltInSpellModifiers.POTENCY));
    }

    DetonateStats(double maxDamage, double blastRadius, double potency) {
        this.maxDamage = maxDamage;
        this.blastRadius = blastRadius;
        this.potency = potency;
    }

    public double getBlastRadius() {
        return blastRadius;
    }

    public float damageAtDistance(double distance) {
        if (!Double.isFinite(distance) || distance < 0) {
            return 0;
        }
        if (distance == 0) return (float) (maxDamage * potency);
        if (distance >= blastRadius) return 0;
        return (float) (maxDamage * (1 - distance / blastRadius) * potency);
    }

    public boolean isSupported() {
        double maximumScaledDamage = maxDamage * potency;
        return maxDamage >= 0 && Double.isFinite(maxDamage)
            && blastRadius >= 0
            && blastRadius <= MAX_BLAST_RADIUS
            && Double.isFinite(blastRadius)
            && potency >= 0
            && Double.isFinite(potency)
            && maximumScaledDamage <= Float.MAX_VALUE
            && Double.isFinite(maximumScaledDamage);
    }
}
