package industries.angelic.uraltezauber.common.spell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.EnumMap;
import java.util.Map;

import org.junit.Test;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellAvailability;
import industries.angelic.uraltezauber.api.spell.SpellCastingAction;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.spell.SpellType;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.api.spell.property.SpellProperties;

public class GlideStatsTest {

    @Test
    public void potencyScalesSpeedAndAccelerationButNotFallSpeed() {
        SpellModifiers modifiers = SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.POTENCY, 1.5)
            .build();

        GlideStats stats = GlideStats.resolve(profile(modifiers));

        assertTrue(stats.isSupported());
        assertEquals(0.6, stats.getSpeed(), 0.000001);
        assertEquals(0.1, stats.getFallSpeed(), 0.000001);
        assertEquals(0.15, stats.getAcceleration(), 0.000001);
    }

    @Test
    public void rejectsUnsafeResolvedBounds() {
        assertFalse(new GlideStats(Double.NaN, 0.1, 0.1).isSupported());
        assertFalse(new GlideStats(65, 0.1, 0.1).isSupported());
        assertFalse(new GlideStats(0.4, 65, 0.1).isSupported());
        assertFalse(new GlideStats(0.4, 0.1, 65).isSupported());
    }

    private static ResolvedSpellProfile profile(SpellModifiers modifiers) {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        SpellProperties properties = SpellProperties.builder()
            .put(BuiltInSpellProperties.SPEED, 0.4D)
            .put(BuiltInSpellProperties.FALL_SPEED, 0.1D)
            .put(BuiltInSpellProperties.ACCELERATION, 0.1D)
            .build();
        SpellDefinition definition = new SpellDefinition(
            SpellIds.GLIDE,
            SpellIds.GLIDE,
            SpellCastingAction.POINT_DOWN,
            availability,
            SpellTier.ADVANCED,
            SpellElement.EARTH,
            SpellType.UTILITY,
            5,
            0,
            0,
            properties);
        return ResolvedSpellProfile.resolve(definition, modifiers);
    }
}
