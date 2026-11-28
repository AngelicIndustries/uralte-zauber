package industries.angelic.uraltezauber.common.spell;

import java.util.Objects;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;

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
