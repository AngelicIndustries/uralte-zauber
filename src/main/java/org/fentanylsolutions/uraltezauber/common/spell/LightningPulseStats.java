package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;

/** Resolved official Lightning Pulse damage, radius, and horizontal repulsion. */
public final class LightningPulseStats {

    private static final double MAX_EFFECT_RADIUS = 128;
    private static final double MAX_REPULSION_VELOCITY = 64;

    private final double effectRadius;
    private final double damage;
    private final double repulsionVelocity;

    public static LightningPulseStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new LightningPulseStats(
            profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            profile.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.REPULSION_VELOCITY));
    }

    LightningPulseStats(double effectRadius, double damage, double repulsionVelocity) {
        this.effectRadius = effectRadius;
        this.damage = damage;
        this.repulsionVelocity = repulsionVelocity;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public double getDamage() {
        return damage;
    }

    public double getRepulsionVelocity() {
        return repulsionVelocity;
    }

    public boolean isSupported() {
        return effectRadius > 0 && effectRadius <= MAX_EFFECT_RADIUS
            && Double.isFinite(effectRadius)
            && damage >= 0
            && damage <= Float.MAX_VALUE
            && Double.isFinite(damage)
            && repulsionVelocity >= 0
            && repulsionVelocity <= MAX_REPULSION_VELOCITY
            && Double.isFinite(repulsionVelocity);
    }
}
