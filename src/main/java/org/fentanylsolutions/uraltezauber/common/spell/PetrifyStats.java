package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Objects;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;

/** Resolved and bounded minimum confinement time for Petrify. */
public final class PetrifyStats {

    static final int MAXIMUM_DURATION_TICKS = 20 * 60 * 60;

    public static int minimumDurationTicks(ResolvedSpellProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return profile
            .scale(BuiltInSpellProperties.MINIMUM_EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
    }

    public static boolean isSupported(int durationTicks) {
        return durationTicks > 0 && durationTicks <= MAXIMUM_DURATION_TICKS;
    }

    private PetrifyStats() {}
}
