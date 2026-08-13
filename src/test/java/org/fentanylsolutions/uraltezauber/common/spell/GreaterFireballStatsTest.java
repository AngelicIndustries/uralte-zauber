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

public class GreaterFireballStatsTest {

    @Test
    public void resolvesOfficialValuesAndIndependentUpgradeChannels() {
        SpellModifiers modifiers = SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.POTENCY, 1.5)
            .multiply(BuiltInSpellModifiers.RANGE, 2)
            .multiply(BuiltInSpellModifiers.BLAST_RADIUS, 1.25)
            .build();
        GreaterFireballStats stats = GreaterFireballStats.resolve(profile(modifiers));

        assertTrue(stats.isSupported());
        assertEquals(40, stats.getRange(), 0);
        assertEquals(9, stats.getDamage(), 0);
        assertEquals(5, stats.getBurnDuration());
        assertEquals(1, stats.getExplosionPower(), 0);
        assertEquals(1.25F, stats.getBlastMultiplier(), 0);
    }

    @Test
    public void rejectsUnsafeResolvedBounds() {
        assertFalse(new GreaterFireballStats(0, 6, 5, 1, 1).isSupported());
        assertFalse(new GreaterFireballStats(20, Double.MAX_VALUE, 5, 1, 1).isSupported());
        assertFalse(new GreaterFireballStats(20, 6, 5, 65, 1).isSupported());
        assertFalse(new GreaterFireballStats(20, 6, 5, 1, 17).isSupported());
    }

    private static ResolvedSpellProfile profile(SpellModifiers modifiers) {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        SpellProperties properties = SpellProperties.builder()
            .put(BuiltInSpellProperties.RANGE, 20D)
            .put(BuiltInSpellProperties.DAMAGE, 6D)
            .put(BuiltInSpellProperties.BURN_DURATION, 5)
            .put(BuiltInSpellProperties.EXPLOSION_POWER, 1D)
            .build();
        SpellDefinition definition = new SpellDefinition(
            SpellIds.GREATER_FIREBALL,
            SpellIds.GREATER_FIREBALL,
            SpellCastingAction.NONE,
            availability,
            SpellTier.ADVANCED,
            SpellElement.FIRE,
            SpellType.PROJECTILE,
            20,
            5,
            30,
            properties);
        return ResolvedSpellProfile.resolve(definition, modifiers);
    }
}
