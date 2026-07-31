package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;

/** Resolved Firebomb values shared by spell, item, and dispenser launches. */
public final class FirebombStats {

    private static final double MAX_RANGE = 1024;
    private static final double MAX_BLAST_RADIUS = 64;
    private static final double MAX_BLAST_MULTIPLIER = 16;

    private final double range;
    private final double directDamage;
    private final double splashDamage;
    private final double blastRadius;
    private final int burnDuration;
    private final double blastMultiplier;

    public static FirebombStats resolve(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new FirebombStats(
            profile.scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE),
            profile.scale(BuiltInSpellProperties.DIRECT_DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.scale(BuiltInSpellProperties.SPLASH_DAMAGE, BuiltInSpellModifiers.POTENCY),
            profile.scale(BuiltInSpellProperties.BLAST_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS),
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.BURN_DURATION),
            profile.getModifiers()
                .get(BuiltInSpellModifiers.BLAST_RADIUS));
    }

    public static FirebombStats base(SpellDefinition definition) {
        return resolve(ResolvedSpellProfile.resolve(definition, SpellModifiers.empty()));
    }

    private FirebombStats(double range, double directDamage, double splashDamage, double blastRadius, int burnDuration,
        double blastMultiplier) {
        this.range = range;
        this.directDamage = directDamage;
        this.splashDamage = splashDamage;
        this.blastRadius = blastRadius;
        this.burnDuration = burnDuration;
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

    public double getBlastRadius() {
        return blastRadius;
    }

    public int getBurnDuration() {
        return burnDuration;
    }

    public double getBlastMultiplier() {
        return blastMultiplier;
    }

    public boolean isSupported() {
        return range > 0 && range <= MAX_RANGE
            && directDamage <= Float.MAX_VALUE
            && splashDamage <= Float.MAX_VALUE
            && blastRadius <= MAX_BLAST_RADIUS
            && blastMultiplier >= 0
            && blastMultiplier <= MAX_BLAST_MULTIPLIER
            && Double.isFinite(blastMultiplier);
    }
}
