package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;

/** Resolved and bounded movement values for one Glide cast. */
public final class GlideStats {

    private static final double MAX_SPEED = 64;
    private static final double MAX_FALL_SPEED = 64;
    private static final double MAX_ACCELERATION = 64;

    private final double speed;
    private final double fallSpeed;
    private final double acceleration;

    public static GlideStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new GlideStats(
            profile.scale(BuiltInSpellProperties.SPEED, BuiltInSpellModifiers.POTENCY),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.FALL_SPEED),
            profile.scale(BuiltInSpellProperties.ACCELERATION, BuiltInSpellModifiers.POTENCY));
    }

    GlideStats(double speed, double fallSpeed, double acceleration) {
        this.speed = speed;
        this.fallSpeed = fallSpeed;
        this.acceleration = acceleration;
    }

    public double getSpeed() {
        return speed;
    }

    public double getFallSpeed() {
        return fallSpeed;
    }

    public double getAcceleration() {
        return acceleration;
    }

    public boolean isSupported() {
        return speed >= 0 && speed <= MAX_SPEED
            && Double.isFinite(speed)
            && fallSpeed >= 0
            && fallSpeed <= MAX_FALL_SPEED
            && Double.isFinite(fallSpeed)
            && acceleration >= 0
            && acceleration <= MAX_ACCELERATION
            && Double.isFinite(acceleration);
    }
}
