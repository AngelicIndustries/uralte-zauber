package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;

/** Resolved and bounded values stored by one Tornado construct. */
public final class TornadoStats {

    private static final int MAX_DURATION = 20 * 60 * 60;
    private static final double MAX_EFFECT_RADIUS = 64;
    private static final double MAX_SPEED = 64;
    private static final double MAX_UPWARD_ACCELERATION = 16;

    private final int duration;
    private final double speed;
    private final double effectRadius;
    private final double damage;
    private final double upwardAcceleration;

    public static TornadoStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new TornadoStats(
            profile.scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.SPEED),
            profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            profile.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.UPWARD_ACCELERATION));
    }

    TornadoStats(int duration, double speed, double effectRadius, double damage, double upwardAcceleration) {
        this.duration = duration;
        this.speed = speed;
        this.effectRadius = effectRadius;
        this.damage = damage;
        this.upwardAcceleration = upwardAcceleration;
    }

    public int getDuration() {
        return duration;
    }

    public double getSpeed() {
        return speed;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public double getDamage() {
        return damage;
    }

    public double getUpwardAcceleration() {
        return upwardAcceleration;
    }

    public boolean isSupported() {
        return duration > 0 && duration <= MAX_DURATION
            && speed >= 0
            && speed <= MAX_SPEED
            && Double.isFinite(speed)
            && effectRadius > 0
            && effectRadius <= MAX_EFFECT_RADIUS
            && Double.isFinite(effectRadius)
            && damage >= 0
            && damage <= Float.MAX_VALUE
            && Double.isFinite(damage)
            && upwardAcceleration >= 0
            && upwardAcceleration <= MAX_UPWARD_ACCELERATION
            && Double.isFinite(upwardAcceleration);
    }
}
