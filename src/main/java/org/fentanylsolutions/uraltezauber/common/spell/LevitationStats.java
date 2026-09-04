package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;

/** Resolved and bounded movement values for one Levitation cast. */
public final class LevitationStats {

    private static final double MAX_SPEED = 64;
    private static final double MAX_ACCELERATION = 64;

    private final double speed;
    private final double acceleration;

    public static LevitationStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new LevitationStats(
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.SPEED),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.ACCELERATION));
    }

    LevitationStats(double speed, double acceleration) {
        this.speed = speed;
        this.acceleration = acceleration;
    }

    public double getSpeed() {
        return speed;
    }

    public double getAcceleration() {
        return acceleration;
    }

    public boolean isSupported() {
        return speed >= 0 && speed <= MAX_SPEED
            && Double.isFinite(speed)
            && acceleration >= 0
            && acceleration <= MAX_ACCELERATION
            && Double.isFinite(acceleration);
    }
}
