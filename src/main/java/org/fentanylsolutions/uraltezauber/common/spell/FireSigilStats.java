package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;

/** Resolved, bounded values used by a placed Fire Sigil. */
public final class FireSigilStats {

    private static final double MAX_RANGE = 1024;
    private static final double MAX_EFFECT_RADIUS = 64;

    private final double range;
    private final double effectRadius;
    private final double damage;
    private final int burnDuration;

    public static FireSigilStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new FireSigilStats(
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            profile.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.BURN_DURATION));
    }

    private FireSigilStats(double range, double effectRadius, double damage, int burnDuration) {
        this.range = range;
        this.effectRadius = effectRadius;
        this.damage = damage;
        this.burnDuration = burnDuration;
    }

    public double getRange() {
        return range;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public double getDamage() {
        return damage;
    }

    public int getBurnDuration() {
        return burnDuration;
    }

    public boolean isSupported() {
        return range > 0 && range <= MAX_RANGE
            && Double.isFinite(range)
            && effectRadius > 0
            && effectRadius <= MAX_EFFECT_RADIUS
            && Double.isFinite(effectRadius)
            && damage >= 0
            && damage <= Float.MAX_VALUE
            && Double.isFinite(damage)
            && burnDuration >= 0;
    }
}
