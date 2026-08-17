package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;

/** Resolved original Lightning Disc properties shared by launch and projectile logic. */
public final class LightningDiscStats {

    private static final double MAX_RANGE = 1024;
    private static final double MAX_SEEKING_STRENGTH = 64;

    private final double range;
    private final double damage;
    private final double seekingStrength;

    public static LightningDiscStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new LightningDiscStats(
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.SEEKING_STRENGTH));
    }

    private LightningDiscStats(double range, double damage, double seekingStrength) {
        this.range = range;
        this.damage = damage;
        this.seekingStrength = seekingStrength;
    }

    public double getRange() {
        return range;
    }

    public double getDamage() {
        return damage;
    }

    public double getSeekingStrength() {
        return seekingStrength;
    }

    public boolean isSupported() {
        return range > 0 && range <= MAX_RANGE
            && Double.isFinite(range)
            && damage >= 0
            && damage <= Float.MAX_VALUE
            && Double.isFinite(damage)
            && seekingStrength >= 0
            && seekingStrength <= MAX_SEEKING_STRENGTH
            && Double.isFinite(seekingStrength);
    }
}
