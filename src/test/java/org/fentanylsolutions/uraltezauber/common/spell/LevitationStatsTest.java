package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.EnumMap;
import java.util.Map;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellCastingAction;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.SpellType;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;
import org.junit.Test;

public class LevitationStatsTest {

    @Test
    public void movementUsesConfigValuesWithoutPotencyScaling() {
        SpellModifiers modifiers = SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.POTENCY, 1.5)
            .build();

        LevitationStats stats = LevitationStats.resolve(profile(modifiers));

        assertTrue(stats.isSupported());
        assertEquals(0.5, stats.getSpeed(), 0.000001);
        assertEquals(0.1, stats.getAcceleration(), 0.000001);
    }

    @Test
    public void rejectsUnsafeResolvedBounds() {
        assertFalse(new LevitationStats(Double.NaN, 0.1).isSupported());
        assertFalse(new LevitationStats(65, 0.1).isSupported());
        assertFalse(new LevitationStats(0.5, 65).isSupported());
    }

    private static ResolvedSpellProfile profile(SpellModifiers modifiers) {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        SpellProperties properties = SpellProperties.builder()
            .put(BuiltInSpellProperties.SPEED, 0.5D)
            .put(BuiltInSpellProperties.ACCELERATION, 0.1D)
            .build();
        SpellDefinition definition = new SpellDefinition(
            SpellIds.LEVITATION,
            SpellIds.LEVITATION,
            SpellCastingAction.POINT_DOWN,
            availability,
            SpellTier.ADVANCED,
            SpellElement.SORCERY,
            SpellType.UTILITY,
            10,
            0,
            0,
            properties);
        return ResolvedSpellProfile.resolve(definition, modifiers);
    }
}
